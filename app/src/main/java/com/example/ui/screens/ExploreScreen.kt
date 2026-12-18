package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.ui.BusinessItem
import com.example.ui.DirectoryState
import com.example.ui.ExploreResultItem
import com.example.ui.ListingTypeFilter
import com.example.ui.PriceRangeFilter
import com.example.ui.PricingTypeFilter
import com.example.data.remote.ProfessionShortcuts
import com.example.ui.SearchCriteria
import com.example.ui.ServiceModeFilter
import com.example.ui.ServiceSearch
import com.example.ui.SortOption
import com.example.ui.UiState
import com.example.ui.components.pressScale
import com.example.ui.components.AppButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppSearchField
import com.example.ui.components.BusinessCard
import com.example.ui.components.BusinessCardSkeleton
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.DirectoryAttribution
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.ListingTypeSegmentedFilter
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.SingleCategoryMultiSubcategoryPickerDialog
import com.example.ui.theme.IconSize
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import kotlinx.coroutines.delay

/** Minimum owner rating, applied on top of the view model's filters. 0 means "any". */
private val RatingOptions = listOf(
    0f to "Всеки рейтинг",
    4.5f to "4.5 и нагоре",
    4f to "4 и нагоре",
    3f to "3 и нагоре"
)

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
    modifier: Modifier = Modifier,
    autoFocusSearch: Boolean = false,
    onAutoFocusConsumed: () -> Unit = {},
    homeCity: String = "",
    serviceModeFilter: ServiceModeFilter = ServiceModeFilter.ALL,
    onSelectServiceModeFilter: (ServiceModeFilter) -> Unit = {},
    /** The business directory beside the listings; null leaves only the listings. */
    directory: DirectoryTab? = null,
    sponsoredListingIds: Set<String> = emptySet(),
    onOpenAiAssistant: (() -> Unit)? = null,
    onListingImpression: ((ServiceListing) -> Unit)? = null
) {
    val reduced = LocalReducedMotion.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var searchFocused by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var priceMenuExpanded by remember { mutableStateOf(false) }
    var pricingTypeMenuExpanded by remember { mutableStateOf(false) }
    var ratingMenuExpanded by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var minRating by rememberSaveable { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    val cityActive = selectedCity != ServiceCatalog.ALL_LOCATIONS && selectedCity != "Всички градове"
    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != null ||
        selectedSubcategories.isNotEmpty() ||
        cityActive ||
        sortOption != SortOption.DEFAULT ||
        serviceModeFilter != ServiceModeFilter.ALL ||
        priceFilter != PriceRangeFilter.ALL ||
        pricingTypeFilter != PricingTypeFilter.ALL ||
        listingTypeFilter != ListingTypeFilter.ALL ||
        minRating > 0f
    val clearAll: () -> Unit = {
        minRating = 0f
        onClearFilters()
    }

    // Every filter that narrows the results, each with its own way back. A profession shortcut
    // (a category plus its subcategories) shows as one chip, so the electrician preset is not
    // thirteen separate chips.
    val profession = remember(selectedCategory, selectedSubcategories) {
        ProfessionShortcuts.matching(selectedCategory, selectedSubcategories)
    }
    val activeFilters: List<ActiveFilter> = buildList {
        if (listingTypeFilter != ListingTypeFilter.ALL) {
            val typeLabel = when (listingTypeFilter) {
                ListingTypeFilter.OFFER -> "Предлагам услуга"
                ListingTypeFilter.REQUEST -> "Търся услуга"
                ListingTypeFilter.COMPANY -> "Фирми"
                ListingTypeFilter.ALL -> ""
            }
            add(ActiveFilter("type", typeLabel) {
                onSelectListingTypeFilter(ListingTypeFilter.ALL)
            })
        }
        if (profession != null) {
            add(ActiveFilter("profession", profession.label) { onSelectCategoryAndSubcategories(null, emptySet()) })
        } else {
            if (selectedCategory != null) {
                add(ActiveFilter("category", selectedCategory.shortName) { onSelectCategory(null) })
            }
            selectedSubcategories.forEach { sub ->
                add(ActiveFilter("sub_$sub", sub) { onToggleSubcategory(sub) })
            }
        }
        if (cityActive) add(ActiveFilter("city", selectedCity) { onSelectCity(ServiceCatalog.ALL_LOCATIONS) })
        if (serviceModeFilter != ServiceModeFilter.ALL) {
            add(ActiveFilter("mode", serviceModeFilter.label) { onSelectServiceModeFilter(ServiceModeFilter.ALL) })
        }
        if (priceFilter != PriceRangeFilter.ALL) {
            add(ActiveFilter("price", priceFilter.label) { onSelectPriceFilter(PriceRangeFilter.ALL) })
        }
        if (pricingTypeFilter != PricingTypeFilter.ALL) {
            add(ActiveFilter("pricing", pricingTypeFilter.label) { onSelectPricingTypeFilter(PricingTypeFilter.ALL) })
        }
        if (minRating > 0f) {
            val label = RatingOptions.firstOrNull { it.first == minRating }?.second ?: "Рейтинг"
            add(ActiveFilter("rating", "Рейтинг $label") { minRating = 0f })
        }
    }

    val quickSubcategories = remember(selectedCategory) {
        selectedCategory?.let { ServiceCatalog.subcategoriesFor(it).take(14) }.orEmpty()
    }
    val trimmedQuery = searchQuery.trim()
    val subcategorySuggestions = remember(trimmedQuery) {
        if (trimmedQuery.length < 2) emptyList() else ServiceCatalog.searchSubcategories(trimmedQuery).take(6)
    }
    val categorySuggestions = remember(trimmedQuery) {
        if (trimmedQuery.length < 2) {
            emptyList()
        } else {
            ServiceCategory.entries.filter {
                it.displayName.contains(trimmedQuery, ignoreCase = true) ||
                    it.shortName.contains(trimmedQuery, ignoreCase = true)
            }.take(3)
        }
    }
    val showSuggestions = searchFocused && (subcategorySuggestions.isNotEmpty() || categorySuggestions.isNotEmpty())

    val searchCriteria = remember(
        searchQuery,
        selectedCategory,
        selectedSubcategories,
        selectedCity,
        sortOption,
        priceFilter,
        pricingTypeFilter,
        listingTypeFilter,
        serviceModeFilter,
        homeCity
    ) {
        SearchCriteria(
            query = searchQuery,
            category = selectedCategory,
            subcategories = selectedSubcategories,
            city = selectedCity,
            sort = sortOption,
            priceFilter = priceFilter,
            pricingTypeFilter = pricingTypeFilter,
            listingTypeFilter = listingTypeFilter,
            mode = serviceModeFilter,
            homeCity = homeCity
        )
    }
    val directoryListing = (directory?.state as? DirectoryState.Ready)?.data
    val directoryPool: List<BusinessItem> = remember(directoryListing) {
        if (directoryListing == null) {
            emptyList()
        } else {
            (directoryListing.featured + directoryListing.items + directoryListing.elsewhere)
                .distinctBy { it.entry.id }
        }
    }
    val listingsData = (filteredServicesState as? UiState.Success)?.data.orEmpty()
    val mergedResults: List<ExploreResultItem> = remember(
        listingsData,
        directoryPool,
        searchCriteria,
        ownerRatings,
        minRating,
        sponsoredListingIds
    ) {
        ServiceSearch.mergeAndSort(
            listings = listingsData,
            businesses = directoryPool,
            criteria = searchCriteria,
            ratings = ownerRatings,
            minRating = minRating,
            sponsoredListingIds = sponsoredListingIds
        )
    }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            delay(Motion.EMPHASIZED.toLong())
            runCatching { focusRequester.requestFocus() }
            onAutoFocusConsumed()
        }
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && searchFocused) focusManager.clearFocus()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = Space.screen, end = Space.screen, top = 14.dp, bottom = 10.dp)
            ) {
                Text(
                    text = "Търсене",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "Услуга, фирма, майстор или град…",
                    focusRequester = focusRequester,
                    onFocusChange = { searchFocused = it },
                    onSearch = { keyboard?.hide() },
                    inputTag = "explore_search_input",
                    clearTag = "clear_search_btn"
                )
            }
            HairlineDivider()

            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("explore_results_list"),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {

                    item(key = "type_filter") {
                        ListingTypeSegmentedFilter(
                            selected = listingTypeFilter,
                            onSelect = onSelectListingTypeFilter,
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 4.dp)
                        )
                    }

                    item(key = "filter_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = Space.screen),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            if (onOpenAiAssistant != null) {
                                item {
                                    AppFilterChip(
                                        selected = false,
                                        onClick = onOpenAiAssistant,
                                        label = "AI Помощник",
                                        leadingIcon = Icons.Rounded.AutoAwesome,
                                        modifier = Modifier.testTag("explore_ai_assistant_chip")
                                    )
                                }
                            }
                            item {
                                val categoryChipLabel = when {
                                    selectedSubcategories.size == 1 -> selectedSubcategories.first()
                                    selectedSubcategories.size > 1 -> "Подкатегории (${selectedSubcategories.size})"
                                    selectedCategory != null -> selectedCategory.shortName
                                    else -> "Категория"
                                }
                                AppFilterChip(
                                    selected = selectedCategory != null || selectedSubcategories.isNotEmpty(),
                                    onClick = { showCategoryPicker = true },
                                    label = categoryChipLabel,
                                    leadingIcon = Icons.Rounded.Category,
                                    trailingIcon = Icons.Rounded.ExpandMore,
                                    modifier = Modifier.testTag("category_subcategory_filter_btn")
                                )
                            }
                            item {
                                AppFilterChip(
                                    selected = cityActive,
                                    onClick = { showCityPicker = true },
                                    label = if (cityActive) selectedCity else "Населено място",
                                    leadingIcon = Icons.Rounded.LocationOn,
                                    trailingIcon = Icons.Rounded.ExpandMore,
                                    modifier = Modifier.testTag("city_dropdown_button")
                                )
                            }
                            item {
                                Box {
                                    AppFilterChip(
                                        selected = serviceModeFilter != ServiceModeFilter.ALL,
                                        onClick = { modeMenuExpanded = true },
                                        label = if (serviceModeFilter == ServiceModeFilter.ALL) "Начин на работа" else serviceModeFilter.label,
                                        leadingIcon = Icons.Rounded.Laptop,
                                        trailingIcon = Icons.Rounded.ExpandMore,
                                        modifier = Modifier.testTag("service_mode_dropdown_button")
                                    )
                                    FilterMenu(
                                        expanded = modeMenuExpanded,
                                        onDismiss = { modeMenuExpanded = false },
                                        options = ServiceModeFilter.entries.map { it to it.label },
                                        selected = serviceModeFilter,
                                        onSelect = onSelectServiceModeFilter
                                    )
                                }
                            }
                            item {
                                Box {
                                    AppFilterChip(
                                        selected = priceFilter != PriceRangeFilter.ALL,
                                        onClick = { priceMenuExpanded = true },
                                        label = if (priceFilter == PriceRangeFilter.ALL) "Цена" else priceFilter.label,
                                        leadingIcon = Icons.Rounded.Payments,
                                        trailingIcon = Icons.Rounded.ExpandMore,
                                        modifier = Modifier.testTag("price_dropdown_button")
                                    )
                                    FilterMenu(
                                        expanded = priceMenuExpanded,
                                        onDismiss = { priceMenuExpanded = false },
                                        options = PriceRangeFilter.entries.map { it to it.label },
                                        selected = priceFilter,
                                        onSelect = onSelectPriceFilter
                                    )
                                }
                            }
                            item {
                                Box {
                                    AppFilterChip(
                                        selected = pricingTypeFilter != PricingTypeFilter.ALL,
                                        onClick = { pricingTypeMenuExpanded = true },
                                        label = if (pricingTypeFilter == PricingTypeFilter.ALL) "Начин на плащане" else pricingTypeFilter.label,
                                        leadingIcon = Icons.Rounded.Schedule,
                                        trailingIcon = Icons.Rounded.ExpandMore,
                                        modifier = Modifier.testTag("pricing_type_dropdown_button")
                                    )
                                    FilterMenu(
                                        expanded = pricingTypeMenuExpanded,
                                        onDismiss = { pricingTypeMenuExpanded = false },
                                        options = PricingTypeFilter.entries.map { it to it.label },
                                        selected = pricingTypeFilter,
                                        onSelect = onSelectPricingTypeFilter
                                    )
                                }
                            }
                            item {
                                Box {
                                    AppFilterChip(
                                        selected = minRating > 0f,
                                        onClick = { ratingMenuExpanded = true },
                                        label = RatingOptions.firstOrNull { it.first == minRating }?.second?.takeIf { minRating > 0f } ?: "Рейтинг",
                                        leadingIcon = Icons.Rounded.Star,
                                        trailingIcon = Icons.Rounded.ExpandMore,
                                        modifier = Modifier.testTag("rating_dropdown_button")
                                    )
                                    FilterMenu(
                                        expanded = ratingMenuExpanded,
                                        onDismiss = { ratingMenuExpanded = false },
                                        options = RatingOptions,
                                        selected = minRating,
                                        onSelect = { minRating = it }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "category_row") {
                        CategoryRow(selected = selectedCategory, onSelect = onSelectCategory)
                    }

                    if (selectedCategory == null) {
                        item(key = "profession_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = Space.screen),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .testTag("explore_profession_row")
                            ) {
                                item(key = "profession_label") {
                                    Text(
                                        text = "Професии",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                items(ProfessionShortcuts.all, key = { "profession_${it.id}" }) { shortcut ->
                                    AppFilterChip(
                                        selected = false,
                                        onClick = { onSelectCategoryAndSubcategories(shortcut.category, shortcut.subcategories) },
                                        label = shortcut.label,
                                        modifier = Modifier.testTag("profession_${shortcut.id}")
                                    )
                                }
                            }
                        }
                    }

                    if (selectedCategory != null && quickSubcategories.isNotEmpty()) {
                        item(key = "quick_subs_${selectedCategory.name}") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = Space.screen),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                            ) {
                                items(quickSubcategories, key = { "sub_pill_$it" }) { sub ->
                                    AppFilterChip(
                                        selected = sub in selectedSubcategories,
                                        onClick = { onToggleSubcategory(sub) },
                                        label = sub,
                                        leadingIcon = if (sub in selectedSubcategories) Icons.Rounded.Check else null
                                    )
                                }
                                item {
                                    AppFilterChip(
                                        selected = false,
                                        onClick = { showCategoryPicker = true },
                                        label = "Всички подкатегории (${ServiceCatalog.subcategoriesFor(selectedCategory).size})",
                                        leadingIcon = Icons.Rounded.Category
                                    )
                                }
                            }
                        }
                    }

                    if (activeFilters.isNotEmpty()) {
                        item(key = "active_filters") {
                            ActiveFiltersStrip(
                                filters = activeFilters,
                                onClearAll = clearAll,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                            )
                        }
                    }

                    val listingsLoading = filteredServicesState is UiState.Loading
                    val directoryLoading = directory?.state is DirectoryState.Loading
                    val listingsError = filteredServicesState as? UiState.Error
                    val showSkeleton = mergedResults.isEmpty() && (listingsLoading || directoryLoading)

                    if (showSkeleton) {
                        items(3, key = { "skeleton_$it" }) {
                            ListingCardSkeleton(
                                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 16.dp)
                            )
                        }
                    } else if (listingsError != null && mergedResults.isEmpty() && directoryPool.isEmpty()) {
                        item(key = "error") {
                            ErrorStateCard(
                                message = listingsError.message,
                                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp)
                            )
                        }
                    } else {
                        item(key = "results_header") {
                            ResultsHeader(
                                sortOption = sortOption,
                                sortMenuExpanded = sortMenuExpanded,
                                onOpenSort = { sortMenuExpanded = true },
                                onDismissSort = { sortMenuExpanded = false },
                                onSelectSort = onSelectSortOption,
                                modifier = Modifier.padding(start = Space.screen, end = 8.dp, top = 12.dp)
                            )
                        }
                        val orderNote = ServiceSearch.explain(
                            SearchCriteria(city = selectedCity, sort = sortOption, homeCity = homeCity)
                        )
                        if (orderNote != null && mergedResults.isNotEmpty()) {
                            item(key = "order_note") {
                                Text(
                                    text = orderNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = Space.screen, end = Space.screen, bottom = 4.dp)
                                        .testTag("explore_order_note")
                                )
                            }
                        }
                        if (mergedResults.isEmpty()) {
                            item(key = "empty") {
                                EmptyState(
                                    title = "Няма намерени резултати",
                                    subtitle = if (hasActiveFilters) {
                                        "Няма резултати по избраните филтри. Опитайте с по-широко търсене или друго населено място."
                                    } else {
                                        "Все още няма публикувани услуги и фирми."
                                    },
                                    art = { SceneIllustration(SceneArt.Search, it) },
                                    actionLabel = if (hasActiveFilters) "Изчисти филтрите" else "Публикувай услуга",
                                    onAction = if (hasActiveFilters) clearAll else onNavigateToCreate,
                                    actionTag = "explore_empty_action"
                                )
                            }
                        } else {
                            items(mergedResults, key = { it.key }) { result ->
                                val itemModifier = Modifier
                                    .padding(start = Space.screen, end = Space.screen, top = 12.dp)
                                    .then(
                                        if (reduced) Modifier else Modifier.animateItem(
                                            fadeInSpec = tween(Motion.STANDARD),
                                            fadeOutSpec = tween(Motion.FAST)
                                        )
                                    )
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
                                            onClick = {
                                                focusManager.clearFocus()
                                                onServiceClick(service.id)
                                            },
                                            onToggleFavorite = { onToggleFavorite(service.id) },
                                            ownerRating = ownerRatings[service.ownerId],
                                            isSponsored = service.id in sponsoredListingIds,
                                            modifier = itemModifier
                                        )
                                    }
                                    is ExploreResultItem.Business -> {
                                        BusinessCard(
                                            item = result.item,
                                            onClick = {
                                                focusManager.clearFocus()
                                                directory?.onOpenBusiness?.invoke(result.item.entry.id)
                                            },
                                            modifier = itemModifier
                                        )
                                    }
                                }
                            }
                            if (directoryLoading) {
                                item(key = "directory_loading_more_skeleton") {
                                    BusinessCardSkeleton(
                                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp)
                                    )
                                }
                            }
                            if (directory != null &&
                                directoryListing?.hasMore == true &&
                                listingTypeFilter != ListingTypeFilter.REQUEST &&
                                priceFilter == PriceRangeFilter.ALL &&
                                pricingTypeFilter == PricingTypeFilter.ALL
                            ) {
                                item(key = "directory_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.screen, vertical = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppButton(
                                            text = "Покажи още фирми",
                                            loadingText = "Зареждане…",
                                            loading = directory.loadingMore,
                                            onClick = directory.onLoadMore,
                                            tone = ButtonTone.Secondary,
                                            height = ControlHeight.medium,
                                            modifier = Modifier.testTag("directory_load_more")
                                        )
                                    }
                                }
                            }
                            if (mergedResults.any { it is ExploreResultItem.Business }) {
                                item(key = "directory_attribution") {
                                    DirectoryAttribution(
                                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showSuggestions,
                    enter = if (reduced) fadeIn(tween(Motion.FAST)) else fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.STANDARD, easing = Motion.EmphasizedDecelerate), expandFrom = Alignment.Top),
                    exit = if (reduced) fadeOut(tween(Motion.INSTANT)) else fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST), shrinkTowards = Alignment.Top),
                    modifier = Modifier.padding(horizontal = Space.screen)
                ) {
                    SuggestionsPanel(
                        query = trimmedQuery,
                        categories = categorySuggestions,
                        subcategories = subcategorySuggestions,
                        onPickCategory = { category ->
                            onSelectCategory(category)
                            onSearchQueryChange("")
                            focusManager.clearFocus()
                        },
                        onPickSubcategory = { category, sub ->
                            onSelectCategoryAndSubcategories(category, setOf(sub))
                            onSearchQueryChange("")
                            focusManager.clearFocus()
                        },
                        onSearchText = {
                            keyboard?.hide()
                            focusManager.clearFocus()
                        }
                    )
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
            onDismiss = { showCityPicker = false },
            contextPlace = selectedCity.takeUnless { BulgarianLocations.isArea(it) } ?: homeCity
        )
    }
}

@Composable
internal fun <T> FilterMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            DropdownMenuItem(
                text = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                },
                trailingIcon = if (isSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = "Избрано", tint = MaterialTheme.colorScheme.primary) }
                } else {
                    null
                },
                onClick = {
                    onSelect(value)
                    onDismiss()
                }
            )
        }
    }
}

/** Every category as a chip, with "Всички категории" in front. Tapping the chosen one clears it. */
@Composable
internal fun CategoryRow(selected: ServiceCategory?, onSelect: (ServiceCategory?) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp)
    ) {
        item {
            AppFilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = "Всички категории",
                leadingIcon = if (selected == null) Icons.Rounded.Check else null,
                modifier = Modifier.testTag("explore_category_all")
            )
        }
        items(ServiceCategory.entries, key = { it.name }) { category ->
            CategoryChip(
                category = category,
                selected = selected == category,
                onClick = { onSelect(if (selected == category) null else category) }
            )
        }
    }
}

/** Category chip with the category's own emblem; selected state uses the navy fill. */
@Composable
private fun CategoryChip(
    category: ServiceCategory,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.pill),
        color = if (selected) scheme.primary else scheme.surfaceContainerLowest,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag("explore_category_${category.name}")
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = category, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = category.shortName,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1
            )
            if (selected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** One active filter as a chip: its label and how to undo just that filter. */
private class ActiveFilter(val key: String, val label: String, val onRemove: () -> Unit)

/**
 * The filters in force, one removable chip each, led by "Изчисти всички" so clearing everything
 * never needs a scroll. One line that scrolls sideways, however many subcategories are picked.
 */
@Composable
private fun ActiveFiltersStrip(
    filters: List<ActiveFilter>,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explore_active_filters"),
        contentPadding = PaddingValues(start = Space.screen - 12.dp, end = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "clear_all") {
            AppTextButton(
                text = "Изчисти всички",
                onClick = onClearAll,
                modifier = Modifier.testTag("clear_all_filters_btn")
            )
        }
        items(filters, key = { "active_${it.key}" }) { filter ->
            RemovableFilterChip(
                label = filter.label,
                onRemove = filter.onRemove,
                modifier = Modifier.testTag("active_filter_${filter.key}")
            )
        }
    }
}

@Composable
private fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(Radius.pill),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        interactionSource = interaction,
        modifier = modifier
            .pressScale(interaction, 0.96f)
            .semantics { contentDescription = "Филтър $label, премахни" }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ControlHeight.small)
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(IconSize.sm))
        }
    }
}

/** Results heading on the left, the sort order on the right where people look for it. */
@Composable
private fun ResultsHeader(
    sortOption: SortOption,
    sortMenuExpanded: Boolean,
    onOpenSort: () -> Unit,
    onDismissSort: () -> Unit,
    onSelectSort: (SortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Резултати",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        Box {
            AppTextButton(
                text = sortOption.label,
                onClick = onOpenSort,
                leadingIcon = Icons.AutoMirrored.Rounded.Sort,
                trailingIcon = Icons.Rounded.ExpandMore,
                contentDescription = "Подреждане: ${sortOption.label}",
                modifier = Modifier.testTag("sort_dropdown_button")
            )
            FilterMenu(
                expanded = sortMenuExpanded,
                onDismiss = onDismissSort,
                options = SortOption.entries.map { it to it.label },
                selected = sortOption,
                onSelect = onSelectSort
            )
        }
    }
}

@Composable
private fun SuggestionsPanel(
    query: String,
    categories: List<ServiceCategory>,
    subcategories: List<Pair<ServiceCategory, String>>,
    onPickCategory: (ServiceCategory) -> Unit,
    onPickSubcategory: (ServiceCategory, String) -> Unit,
    onSearchText: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explore_suggestions")
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            SuggestionRow(
                icon = Icons.Rounded.Search,
                text = buildAnnotatedString {
                    append("Търси „")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(query) }
                    append("“")
                },
                caption = null,
                onClick = onSearchText
            )
            if (categories.isNotEmpty() || subcategories.isNotEmpty()) {
                HairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
            categories.forEach { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickCategory(category) }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryEmblem(category = category, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(highlight(category.displayName, query), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Категория", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            subcategories.forEach { (category, sub) ->
                SuggestionRow(
                    icon = Icons.Rounded.NorthWest,
                    text = highlight(sub, query),
                    caption = category.shortName,
                    onClick = { onPickSubcategory(category, sub) }
                )
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    icon: ImageVector,
    text: AnnotatedString,
    caption: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Bolds the part of [text] that matches the query, so users see why a suggestion appeared. */
private fun highlight(text: String, query: String): AnnotatedString = buildAnnotatedString {
    val index = if (query.isBlank()) -1 else text.indexOf(query, ignoreCase = true)
    if (index < 0) {
        append(text)
    } else {
        append(text.substring(0, index))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(index, index + query.length)) }
        append(text.substring(index + query.length))
    }
}


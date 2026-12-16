package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.directory.DirectoryProfession
import com.example.data.directory.DirectoryProfessions
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.ui.BusinessItem
import com.example.ui.DirectoryListing
import com.example.ui.DirectoryOverview
import com.example.ui.DirectorySort
import com.example.ui.DirectoryState
import com.example.ui.addedOn
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BusinessCardCompact
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.DirectoryAttribution
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SearchLauncher
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkeletonBlock
import com.example.ui.components.countLabel
import com.example.ui.components.flushStart
import com.example.ui.components.formatEpochDay
import com.example.ui.components.pressScale
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

/** Where the front page of the directory leads. An empty place means the whole country. */
class CatalogueActions(
    val onBack: () -> Unit,
    val onSearch: () -> Unit,
    val onSelectPlace: (String) -> Unit,
    val onOpenCategory: (ServiceCategory) -> Unit,
    val onOpenProfession: (DirectoryProfession) -> Unit,
    /** Every business of the chosen settlement. */
    val onOpenPlace: () -> Unit,
    val onOpenBusiness: (String) -> Unit,
    val onOpenAbout: () -> Unit,
    val onRetry: () -> Unit
)

/**
 * The front page of the directory: search, place, services, and what the chosen settlement has to
 * offer. Each row is there only when real records fill it, so the page never promises more than it has.
 */
@Composable
fun DirectoryCatalogueScreen(
    place: String,
    state: DirectoryState<DirectoryOverview>,
    actions: CatalogueActions,
    modifier: Modifier = Modifier
) {
    val overview = (state as? DirectoryState.Ready)?.data?.takeIf { place.isNotBlank() }
    DirectoryListPage(title = "Фирмен каталог", onBack = actions.onBack, modifier = modifier) {
        item(key = "search") {
            SearchLauncher(
                onClick = actions.onSearch,
                placeholder = "Име на фирма, услуга или град…",
                tag = "catalogue_search",
                modifier = Modifier.padding(horizontal = Space.screen)
            )
        }
        item(key = "places") { PlaceRow(place, actions.onSelectPlace) }
        item(key = "popular") { PopularServices(overview, actions.onOpenProfession) }
        if (place.isBlank()) {
            item(key = "choose_place") {
                EmptyState(
                    title = "Изберете населено място",
                    subtitle = "Тогава ще видите препоръчаните, най-добре оценените и новите фирми там.",
                    art = { SceneIllustration(SceneArt.Search, it) },
                    actionLabel = "Фирми от цялата страна",
                    onAction = actions.onOpenPlace,
                    actionTag = "catalogue_whole_country"
                )
            }
        } else {
            placeSections(place, state, actions)
        }
        item(key = "categories") { AllCategories(overview, actions.onOpenCategory) }
        item(key = "about") {
            Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp)) {
                AppTextButton(
                    text = "За каталога и знаците",
                    onClick = actions.onOpenAbout,
                    leadingIcon = Icons.Rounded.Info,
                    modifier = Modifier
                        .flushStart()
                        .testTag("catalogue_about")
                )
                DirectoryAttribution(modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

private fun LazyListScope.placeSections(place: String, state: DirectoryState<DirectoryOverview>, actions: CatalogueActions) {
    when (state) {
        DirectoryState.Loading -> item(key = "loading") { RowSkeleton() }

        DirectoryState.Unavailable -> item(key = "unavailable") {
            EmptyState(
                title = "Каталогът не е достъпен в момента",
                subtitle = "Опитайте отново по-късно.",
                art = { SceneIllustration(SceneArt.Search, it) },
                actionLabel = "Опитай отново",
                onAction = actions.onRetry,
                actionTag = "catalogue_retry"
            )
        }

        is DirectoryState.Failed -> item(key = "failed") {
            Column(
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ErrorStateCard(message = state.message)
                AppOutlinedButton(
                    text = "Опитай отново",
                    onClick = actions.onRetry,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalogue_retry")
                )
            }
        }

        is DirectoryState.Ready -> {
            val found = state.data
            val city = found.place.ifBlank { place }
            val here = BulgarianLocations.inPlace(city)
            if (found.fromCache) item(key = "saved") { SavedDataNote() }
            if (found.total == 0) {
                item(key = "empty") {
                    EmptyState(
                        title = "Още няма фирми $here",
                        subtitle = "Каталогът се попълва постепенно. Изберете друго населено място наблизо.",
                        art = { SceneIllustration(SceneArt.Search, it) }
                    )
                }
            }
            if (found.topRated.isNotEmpty()) {
                item(key = "top_rated") {
                    BusinessRow(
                        title = "Най-добре оценени",
                        subtitle = "Първите места по услуги, според отзивите в УслугиБГ",
                        items = found.topRated,
                        group = "top",
                        onOpen = actions.onOpenBusiness
                    )
                }
            }
            if (found.recommended.isNotEmpty()) {
                item(key = "recommended") {
                    BusinessRow(
                        title = "Препоръчани $here",
                        subtitle = "Първо потвърдените фирми, после тези с най-пълни данни",
                        items = found.recommended,
                        group = "recommended",
                        onOpen = actions.onOpenBusiness
                    )
                }
            }
            if (found.total > 0) {
                item(key = "open_place") {
                    AppButton(
                        text = if (found.isComplete) "Виж всички (${found.total})" else "Виж всички",
                        onClick = actions.onOpenPlace,
                        tone = ButtonTone.Secondary,
                        height = ControlHeight.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Space.screen, end = Space.screen, top = 16.dp)
                            .testTag("catalogue_open_place")
                    )
                }
                if (found.topRated.isEmpty()) {
                    item(key = "no_ranking") {
                        NoRankingCard(actions.onOpenAbout, Modifier.padding(start = Space.screen, end = Space.screen, top = 16.dp))
                    }
                }
            }
            if (found.newest.isNotEmpty()) {
                item(key = "newest") {
                    BusinessRow(
                        title = "Скоро добавени",
                        subtitle = "Последното добавяне е от ${formatEpochDay(found.newest.maxOf { addedOn(it.entry) })}",
                        items = found.newest,
                        group = "newest",
                        onOpen = actions.onOpenBusiness
                    )
                }
            }
            if (found.nearby.isNotEmpty()) {
                item(key = "nearby") {
                    BusinessRow(
                        title = "Около $city",
                        subtitle = "Фирми от други населени места в областта",
                        items = found.nearby,
                        group = "nearby",
                        onOpen = actions.onOpenBusiness
                    )
                }
            }
        }
    }
}

/** The chosen place and the towns around it, one tap away. Everything below follows the choice. */
@Composable
private fun PlaceRow(place: String, onSelect: (String) -> Unit) {
    var isPicking by remember { mutableStateOf(false) }
    val others = remember(place) { BulgarianLocations.quickCities(place).filter { it != place } }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 12.dp)
            .testTag("catalogue_places")
    ) {
        item(key = "chosen") {
            AppFilterChip(
                selected = place.isNotBlank(),
                onClick = { isPicking = true },
                label = place.ifBlank { "Населено място" },
                leadingIcon = Icons.Rounded.LocationOn,
                trailingIcon = Icons.Rounded.ExpandMore,
                modifier = Modifier.testTag("catalogue_place")
            )
        }
        items(others, key = { "quick_$it" }) { city ->
            AppFilterChip(
                selected = false,
                onClick = { onSelect(city) },
                label = city,
                modifier = Modifier.testTag("catalogue_place_$city")
            )
        }
    }
    if (isPicking) PlacePicker(place, onSelect) { isPicking = false }
}

@Composable
private fun PlacePicker(place: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    CityPickerDialog(
        selectedCities = setOf(place.ifBlank { ServiceCatalog.ALL_LOCATIONS }),
        multiSelect = false,
        includeAllOption = true,
        onConfirm = { picked -> picked.firstOrNull()?.let { onSelect(if (BulgarianLocations.isArea(it)) "" else it) } },
        onDismiss = onDismiss,
        contextPlace = place
    )
}

/** "12 фирми" when the whole settlement was read, nothing when the number would be a guess. */
private fun countOf(overview: DirectoryOverview?, count: Int?): String? = when {
    overview?.isComplete != true -> null
    count == null -> "Още няма фирми"
    else -> countLabel(count, "фирма", "фирми")
}

/** The most wanted services in two rows that scroll sideways, like the categories on Home. */
@Composable
private fun PopularServices(overview: DirectoryOverview?, onOpen: (DirectoryProfession) -> Unit) {
    Column {
        SectionHeader(
            title = "Популярни услуги",
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.xl, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .testTag("catalogue_services"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DirectoryProfessions.popular.chunked(2).forEach { pair ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { ServiceTile(it, countOf(overview, overview?.byProfession?.get(it.id)), onClick = { onOpen(it) }) }
                }
            }
        }
    }
}

@Composable
private fun ServiceTile(profession: DirectoryProfession, count: String?, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = Modifier
            // Wider with larger letters, so a long service name is not broken in the middle of a word.
            .width(180.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.4f))
            .pressScale(interaction, 0.96f)
            .testTag("catalogue_service_${profession.id}")
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(profession.label, count).joinToString(", ") }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = profession.category, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profession.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (count != null) {
                    Text(
                        text = count,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Every category of the app as one list. The ones with businesses in the chosen place come first. */
@Composable
private fun AllCategories(overview: DirectoryOverview?, onOpen: (ServiceCategory) -> Unit) {
    val ordered = remember(overview) {
        ServiceCategory.entries.filter { DirectoryProfessions.inCategory(it).isNotEmpty() }
            .sortedByDescending { if (overview?.isComplete == true) overview.byCategory[it.name] ?: 0 else 0 }
    }
    Column {
        SectionHeader(
            title = "Всички категории",
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section, bottom = 12.dp)
        )
        AppCard(modifier = Modifier.padding(horizontal = Space.screen)) {
            ordered.forEachIndexed { index, category ->
                if (index > 0) HairlineDivider(modifier = Modifier.padding(start = 72.dp))
                Surface(
                    onClick = { onOpen(category) },
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.testTag("catalogue_category_${category.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryEmblem(category = category, modifier = Modifier.size(40.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(text = category.displayName, style = MaterialTheme.typography.titleSmall)
                            countOf(overview, overview?.byCategory?.get(category.name))?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessRow(title: String, subtitle: String, items: List<BusinessItem>, group: String, onOpen: (String) -> Unit) {
    Column(modifier = Modifier.testTag("catalogue_$group")) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.section, bottom = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.screen),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.entry.id }) { item ->
                BusinessCardCompact(item = item, onClick = { onOpen(item.entry.id) }, modifier = Modifier.width(224.dp))
            }
        }
    }
}

@Composable
private fun RowSkeleton() {
    Column(
        modifier = Modifier
            .padding(start = Space.screen, top = Space.section)
            .testTag("catalogue_loading")
    ) {
        SkeletonBlock(modifier = Modifier.width(200.dp).height(22.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState(), enabled = false),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) { SkeletonBlock(modifier = Modifier.width(224.dp).height(196.dp)) }
        }
    }
}

/** What a category or settlement page is showing. An empty place means the whole country. */
data class BrowseChoice(
    val category: ServiceCategory? = null,
    val profession: DirectoryProfession? = null,
    val place: String = "",
    val sort: DirectorySort = DirectorySort.NAME
)

class BrowseActions(
    val onBack: () -> Unit,
    val onChange: (BrowseChoice) -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpenBusiness: (String) -> Unit,
    val onOpenAbout: () -> Unit
)

/**
 * One category, or one settlement. The place decides every result: only when it has few does a
 * separate group follow with businesses from other places, under its own title.
 */
@Composable
fun DirectoryBrowseScreen(
    choice: BrowseChoice,
    /** True on the page of a category: then the category is the page, not a filter. */
    isCategoryPage: Boolean,
    state: DirectoryState<DirectoryListing>,
    loadingMore: Boolean,
    actions: BrowseActions,
    modifier: Modifier = Modifier
) {
    var isPicking by remember { mutableStateOf(false) }
    val title = when {
        isCategoryPage -> choice.category?.shortName.orEmpty()
        else -> choice.place.ifBlank { "Цялата страна" }
    }
    DirectoryListPage(title = title, onBack = actions.onBack, modifier = modifier) {
        item(key = "filters") {
            LazyRow(contentPadding = PaddingValues(horizontal = Space.screen), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AppFilterChip(
                        selected = choice.place.isNotBlank(),
                        onClick = { isPicking = true },
                        label = choice.place.ifBlank { "Цялата страна" },
                        leadingIcon = Icons.Rounded.LocationOn,
                        trailingIcon = Icons.Rounded.ExpandMore,
                        modifier = Modifier.testTag("browse_place")
                    )
                }
                item { SortChip(selected = choice.sort, onSelect = { actions.onChange(choice.copy(sort = it)) }) }
            }
        }
        if (!isCategoryPage) {
            item(key = "category") {
                CategoryRow(selected = choice.category, onSelect = { actions.onChange(choice.copy(category = it, profession = null)) })
            }
        }
        if (choice.category != null) {
            item(key = "professions") {
                ProfessionRow(
                    category = choice.category,
                    selected = choice.profession,
                    onSelect = { actions.onChange(choice.copy(profession = it)) }
                )
            }
        }
        directoryResults(
            state = state,
            title = { titleFor(it, "", choice.category) },
            loadingMore = loadingMore,
            actions = ResultsActions(
                onRetry = actions.onRetry,
                onLoadMore = actions.onLoadMore,
                onOpenBusiness = actions.onOpenBusiness,
                onOpenAbout = actions.onOpenAbout,
                emptyLabel = if (choice.place.isNotBlank()) "Виж в цялата страна" else "Назад",
                onEmpty = if (choice.place.isNotBlank()) ({ actions.onChange(choice.copy(place = "")) }) else actions.onBack,
                unavailableLabel = "Опитай отново",
                onUnavailable = actions.onRetry
            ),
            explainsRanking = true
        )
    }
    if (isPicking) PlacePicker(choice.place, { actions.onChange(choice.copy(place = it)) }) { isPicking = false }
}

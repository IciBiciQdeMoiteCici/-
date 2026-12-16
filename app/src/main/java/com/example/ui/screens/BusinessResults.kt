package com.example.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.directory.DirectoryProfession
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRanking
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCategory
import com.example.ui.BusinessItem
import com.example.ui.DirectoryListing
import com.example.ui.DirectorySort
import com.example.ui.DirectoryState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BusinessCard
import com.example.ui.components.BusinessCardSkeleton
import com.example.ui.components.ButtonTone
import com.example.ui.components.DirectoryAttribution
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.countLabel
import com.example.ui.components.flushStart
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Space
import com.example.ui.theme.extended

/**
 * The "Фирми" half of the search screen. It shares the text, category and place with the listings,
 * so switching between the two keeps what the person is looking for.
 */
class DirectoryTab(
    val selected: Boolean,
    val state: DirectoryState<DirectoryListing>,
    val loadingMore: Boolean,
    val profession: DirectoryProfession?,
    val remoteOnly: Boolean,
    val sort: DirectorySort = DirectorySort.NAME,
    val onSelectSort: (DirectorySort) -> Unit = {},
    /** The front page of the directory; null where it cannot be opened. */
    val onOpenCatalogue: (() -> Unit)? = null,
    val onSelect: (Boolean) -> Unit,
    val onSelectProfession: (DirectoryProfession?) -> Unit,
    val onToggleRemote: () -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpenBusiness: (String) -> Unit,
    val onOpenAbout: () -> Unit
)

internal fun LazyListScope.businessResults(
    tab: DirectoryTab,
    text: String,
    category: ServiceCategory?,
    place: String?,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onPickPlace: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenBusiness: (String) -> Unit
) {
    val hasFilters = text.isNotBlank() || category != null || place != null || tab.profession != null || tab.remoteOnly

    if (!hasFilters && tab.onOpenCatalogue != null) {
        item(key = "directory_catalogue") {
            CatalogueCard(
                onClick = tab.onOpenCatalogue,
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 4.dp, bottom = 8.dp)
            )
        }
    }
    item(key = "directory_filters") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = Space.screen),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            item {
                AppFilterChip(
                    selected = place != null,
                    onClick = onPickPlace,
                    label = place ?: "Населено място",
                    leadingIcon = Icons.Rounded.LocationOn,
                    trailingIcon = Icons.Rounded.ExpandMore,
                    modifier = Modifier.testTag("directory_place_filter")
                )
            }
            item {
                AppFilterChip(
                    selected = tab.remoteOnly,
                    onClick = tab.onToggleRemote,
                    label = "Работят дистанционно",
                    leadingIcon = if (tab.remoteOnly) Icons.Rounded.Check else Icons.Rounded.Laptop,
                    modifier = Modifier.testTag("directory_remote_filter")
                )
            }
            item { SortChip(selected = tab.sort, onSelect = tab.onSelectSort) }
        }
    }
    item(key = "directory_categories") {
        CategoryRow(selected = category, onSelect = onSelectCategory)
    }
    item(key = "directory_professions") {
        ProfessionRow(category = category, selected = tab.profession, onSelect = tab.onSelectProfession)
    }

    directoryResults(
        state = tab.state,
        title = { titleFor(it, text, category) },
        loadingMore = tab.loadingMore,
        actions = ResultsActions(
            onRetry = tab.onRetry,
            onLoadMore = tab.onLoadMore,
            onOpenBusiness = onOpenBusiness,
            onOpenAbout = tab.onOpenAbout,
            emptyLabel = if (hasFilters) "Изчисти филтрите" else "Виж обявите",
            onEmpty = if (hasFilters) onClearFilters else ({ tab.onSelect(false) }),
            unavailableLabel = "Виж обявите",
            onUnavailable = { tab.onSelect(false) }
        )
    )
}

internal class ResultsActions(
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onOpenBusiness: (String) -> Unit,
    val onOpenAbout: () -> Unit,
    /** The way on when nothing was found. */
    val emptyLabel: String,
    val onEmpty: () -> Unit,
    val unavailableLabel: String,
    val onUnavailable: () -> Unit
)

/** A list of businesses in every state it can be in. The search and the category pages share it. */
internal fun LazyListScope.directoryResults(
    state: DirectoryState<DirectoryListing>,
    title: (DirectoryListing) -> String,
    loadingMore: Boolean,
    actions: ResultsActions,
    /** Says why there is no first, second and third place yet. */
    explainsRanking: Boolean = false
) {
    when (state) {
        DirectoryState.Loading -> items(4, key = { "directory_skeleton_$it" }) {
            BusinessCardSkeleton(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp))
        }

        DirectoryState.Unavailable -> item(key = "directory_unavailable") {
            EmptyState(
                title = "Каталогът не е достъпен в момента",
                subtitle = "Опитайте отново по-късно.",
                art = { SceneIllustration(SceneArt.Search, it) },
                actionLabel = actions.unavailableLabel,
                onAction = actions.onUnavailable,
                actionTag = "directory_show_listings"
            )
        }

        is DirectoryState.Failed -> item(key = "directory_error") {
            Column(
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ErrorStateCard(message = state.message)
                AppOutlinedButton(
                    text = "Опитай отново",
                    onClick = actions.onRetry,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_retry")
                )
            }
        }

        is DirectoryState.Ready -> {
            val found = state.data
            item(key = "directory_header") {
                DirectoryResultsHeader(
                    title = title(found),
                    count = found.count,
                    hasMore = found.hasMore,
                    onOpenAbout = actions.onOpenAbout
                )
            }
            if (found.fromCache) item(key = "directory_saved") { SavedDataNote() }
            sortNote(found)?.let { note ->
                item(key = "directory_sort_note") {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = Space.screen, end = Space.screen, top = 4.dp)
                            .testTag("directory_sort_note")
                    )
                }
            }
            if (explainsRanking && found.hasRanking && found.featured.isEmpty() && found.count > 0) {
                item(key = "directory_no_ranking") {
                    NoRankingCard(actions.onOpenAbout, Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp))
                }
            }
            if (found.featured.isNotEmpty()) {
                item(key = "directory_featured_header") {
                    GroupTitle(title = "Най-добре оценени", subtitle = "Първите места според отзивите в УслугиБГ", top = 12.dp)
                }
                businessItems(found.featured, "featured", actions.onOpenBusiness)
                if (found.items.isNotEmpty()) {
                    item(key = "directory_others_header") {
                        GroupTitle(title = "Други фирми")
                    }
                }
            }
            businessItems(found.items, "business", actions.onOpenBusiness)
            if (found.hasMore) {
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
                            loading = loadingMore,
                            onClick = actions.onLoadMore,
                            tone = ButtonTone.Secondary,
                            height = ControlHeight.medium,
                            modifier = Modifier.testTag("directory_load_more")
                        )
                    }
                }
            }
            if (found.count == 0 && found.elsewhere.isNotEmpty()) {
                item(key = "directory_none_here") {
                    InlineMessage(
                        text = "Още няма такъв запис за ${found.city}. Ето фирми от други населени места.",
                        tone = PillTone.Neutral,
                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp)
                    )
                }
            }
            if (found.count == 0 && found.elsewhere.isEmpty()) {
                item(key = "directory_empty") {
                    EmptyState(
                        title = "Няма намерени фирми",
                        subtitle = "Каталогът се попълва постепенно. Опитайте друга услуга или по-голямо населено място.",
                        art = { SceneIllustration(SceneArt.Search, it) },
                        actionLabel = actions.emptyLabel,
                        onAction = actions.onEmpty,
                        actionTag = "directory_empty_action"
                    )
                }
            }
            if (found.elsewhere.isNotEmpty()) {
                item(key = "directory_elsewhere_header") {
                    GroupTitle(title = "В други населени места")
                }
                businessItems(found.elsewhere, "elsewhere", actions.onOpenBusiness)
            }
            if (found.count > 0 || found.elsewhere.isNotEmpty()) {
                item(key = "directory_attribution") {
                    DirectoryAttribution(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp))
                }
            }
        }
    }
}

/** Says what the chosen order can and cannot tell, or nothing when there is nothing to add. */
private fun sortNote(found: DirectoryListing): String? = when {
    found.count < 2 -> null
    found.sort == DirectorySort.RATING && found.featured.isEmpty() && found.items.none { it.reviews.count > 0 } ->
        "Тези фирми още нямат отзиви в УслугиБГ, затова са подредени по име."
    found.sort != DirectorySort.NAME && found.hasMore -> "Подредени са само показаните фирми."
    else -> null
}

@Composable
internal fun SavedDataNote() {
    InlineMessage(
        text = "Няма връзка с интернет. Това са данните, запазени на телефона при последното отваряне.",
        tone = PillTone.Neutral,
        modifier = Modifier
            .padding(start = Space.screen, end = Space.screen, top = 12.dp)
            .testTag("directory_saved_note")
    )
}

/** Why nobody has a medal here: places are earned with reviews, and there are not enough yet. */
@Composable
internal fun NoRankingCard(onOpenAbout: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("directory_no_ranking")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
            Text(text = "Още няма първи три", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Местата се дават само по отзиви от клиенти в УслугиБГ. Нужна е фирма с потвърден собственик и поне " +
                    "${DirectoryRanking.FEATURED_MIN_REVIEWS} отзива.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            AppTextButton(
                text = "Как се избират",
                onClick = onOpenAbout,
                modifier = Modifier
                    .flushStart()
                    .testTag("directory_ranking_explained")
            )
        }
    }
}

/** The way from the search to the front page of the directory. */
@Composable
private fun CatalogueCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(
        onClick = onClick,
        color = MaterialTheme.extended.offerContainer,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .testTag("directory_catalogue_card")
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
            ) {
                Text(text = "Разгледайте каталога", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Услуги, населени места и препоръчани фирми",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.extended.onOfferContainer
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun SortChip(selected: DirectorySort, onSelect: (DirectorySort) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        AppFilterChip(
            selected = selected != DirectorySort.NAME,
            onClick = { isOpen = true },
            label = if (selected == DirectorySort.NAME) "Подреди" else selected.label,
            leadingIcon = Icons.AutoMirrored.Rounded.Sort,
            trailingIcon = Icons.Rounded.ExpandMore,
            modifier = Modifier.testTag("directory_sort")
        )
        FilterMenu(
            expanded = isOpen,
            onDismiss = { isOpen = false },
            options = DirectorySort.entries.map { it to it.label },
            selected = selected,
            onSelect = onSelect
        )
    }
}

internal fun titleFor(found: DirectoryListing, text: String, category: ServiceCategory?): String {
    val what = found.professions.singleOrNull()?.label
        ?: if (text.isNotBlank()) return "Резултати за „${text.trim()}“" else category?.shortName ?: "Фирми"
    return "$what ${if (found.city.isEmpty()) "в цялата страна" else BulgarianLocations.inPlace(found.city)}"
}

private fun LazyListScope.businessItems(items: List<BusinessItem>, group: String, onOpen: (String) -> Unit) {
    items(items, key = { "${group}_${it.entry.id}" }) { item ->
        BusinessCard(
            item = item,
            onClick = { onOpen(item.entry.id) },
            modifier = Modifier
                .padding(start = Space.screen, end = Space.screen, top = 12.dp)
                .glide(this)
        )
    }
}

@Composable
private fun Modifier.glide(scope: LazyItemScope): Modifier =
    if (LocalReducedMotion.current) this else with(scope) {
        this@glide.animateItem(fadeInSpec = tween(Motion.STANDARD), fadeOutSpec = tween(Motion.FAST))
    }

/** One group of the results, a step below the title of the whole list. */
@Composable
private fun GroupTitle(title: String, subtitle: String? = null, top: Dp = Space.section) {
    Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = top)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DirectoryResultsHeader(title: String, count: Int, hasMore: Boolean, onOpenAbout: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.screen, end = 8.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            if (count > 0) {
                Text(
                    text = if (hasMore) "Показани са първите $count" else countLabel(count, "фирма", "фирми"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        AppTextButton(
            text = "За каталога",
            onClick = onOpenAbout,
            leadingIcon = Icons.Rounded.Info,
            modifier = Modifier.testTag("directory_about_button")
        )
    }
}

@Composable
internal fun ProfessionRow(
    category: ServiceCategory?,
    selected: DirectoryProfession?,
    onSelect: (DirectoryProfession?) -> Unit
) {
    val shown = category?.let(DirectoryProfessions::inCategory) ?: DirectoryProfessions.popular
    // The chosen one leads, so it stays in sight when the row is opened again.
    val ordered = if (selected == null) shown else listOf(selected) + shown.filter { it != selected }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 8.dp)
            .testTag("directory_professions")
    ) {
        items(ordered, key = { it.id }) { profession ->
            val isSelected = profession == selected
            AppFilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) null else profession) },
                label = profession.label,
                leadingIcon = if (isSelected) Icons.Rounded.Check else null,
                modifier = Modifier.testTag("directory_profession_${profession.id}")
            )
        }
    }
}

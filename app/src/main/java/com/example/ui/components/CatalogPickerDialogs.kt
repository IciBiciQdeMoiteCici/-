package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.ui.theme.Radius
import com.example.ui.theme.extended

/**
 * Searchable multi-selection modal for choosing one or more subcategories under a category
 * (for listing creation/editing as well as Explore filtering).
 */
@Composable
fun SingleCategoryMultiSubcategoryPickerDialog(
    initialCategory: ServiceCategory?,
    initialSubcategories: Set<String>,
    allowClearAll: Boolean,
    onConfirm: (category: ServiceCategory?, subcategories: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var focusedCategory by remember { mutableStateOf<ServiceCategory?>(initialCategory) }
    var pickedSubcategories by remember { mutableStateOf(initialSubcategories) }

    val matchingSubcategories = remember(search, focusedCategory) {
        if (search.isBlank()) {
            focusedCategory?.let { cat -> ServiceCatalog.subcategoriesFor(cat).map { cat to it } }.orEmpty()
        } else {
            ServiceCatalog.searchSubcategories(search, focusedCategory)
        }
    }

    val matchingCategories = remember(search) {
        val clean = search.trim().lowercase()
        ServiceCategory.entries.filter { cat ->
            clean.isBlank() ||
                cat.displayName.lowercase().contains(clean) ||
                cat.subtitle.lowercase().contains(clean) ||
                ServiceCatalog.subcategoriesFor(cat).any { it.lowercase().contains(clean) }
        }
    }

    PickerSheet(
        title = focusedCategory?.displayName ?: "Избор на категория и подкатегории",
        subtitle = if (focusedCategory != null) {
            "Отметнете една или няколко услуги (${pickedSubcategories.size} избрани)"
        } else {
            "Над ${ServiceCatalog.allSubcategoriesCount()} конкретни дейности"
        },
        onDismiss = onDismiss,
        onBack = if (focusedCategory != null) {
            { focusedCategory = null }
        } else {
            null
        },
        backTag = "multi_picker_back_categories",
        search = search,
        onSearchChange = { search = it },
        searchPlaceholder = "Търсене на професия, дейност или ремонт…",
        searchTag = "catalog_multi_picker_search",
        selection = if (pickedSubcategories.isNotEmpty()) {
            {
                SelectedChipsStrip(
                    label = "Избрани услуги (${pickedSubcategories.size})",
                    items = pickedSubcategories.toList(),
                    onRemove = { sub -> pickedSubcategories = pickedSubcategories - sub },
                    onClearAll = { pickedSubcategories = emptySet() },
                    clearTag = "clear_selected_subcategories_btn"
                )
            }
        } else {
            null
        },
        footer = {
            AppOutlinedButton(
                text = "Отказ",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            val confirmLabel = when {
                pickedSubcategories.isNotEmpty() -> "Потвърди избора (${pickedSubcategories.size})"
                focusedCategory != null && allowClearAll -> "Покажи категорията"
                else -> "Потвърди избора"
            }
            AppButton(
                text = confirmLabel,
                onClick = {
                    onConfirm(focusedCategory, pickedSubcategories)
                    onDismiss()
                },
                enabled = allowClearAll || pickedSubcategories.isNotEmpty() || focusedCategory == ServiceCategory.OTHER,
                modifier = Modifier
                    .weight(1.45f)
                    .tagIf("confirm_multi_subcategories_btn")
            )
        }
    ) {
        if (allowClearAll && focusedCategory == null && search.isBlank()) {
            item {
                OptionRow(
                    text = "Всички категории и подкатегории",
                    selected = initialCategory == null && pickedSubcategories.isEmpty(),
                    onClick = {
                        onConfirm(null, emptySet())
                        onDismiss()
                    }
                )
            }
        }

        if (focusedCategory != null) {
            val activeCat = focusedCategory!!
            if (allowClearAll && search.isBlank()) {
                item {
                    OptionRow(
                        text = "Цялата категория: ${activeCat.displayName}",
                        selected = pickedSubcategories.isEmpty(),
                        onClick = {
                            onConfirm(activeCat, emptySet())
                            onDismiss()
                        }
                    )
                }
            }
            items(matchingSubcategories, key = { (cat, sub) -> "${cat.name}_$sub" }) { (_, sub) ->
                val checked = sub in pickedSubcategories
                MultiSubcategoryRow(
                    categoryLabel = null,
                    subcategory = sub,
                    checked = checked,
                    onToggle = {
                        pickedSubcategories = if (checked) pickedSubcategories - sub else pickedSubcategories + sub
                    }
                )
            }
        } else if (search.isNotBlank()) {
            items(matchingCategories, key = { "cat_${it.name}" }) { cat ->
                CategoryPickerRow(
                    category = cat,
                    selected = focusedCategory == cat,
                    count = ServiceCatalog.subcategoriesFor(cat).size,
                    onClick = {
                        if (focusedCategory != cat) {
                            pickedSubcategories = pickedSubcategories.filter { it in ServiceCatalog.subcategoriesFor(cat) }.toSet()
                        }
                        focusedCategory = cat
                    }
                )
            }
            if (matchingSubcategories.isNotEmpty()) {
                item { ResultsLabel("Намерени подкатегории (${matchingSubcategories.size})") }
                items(matchingSubcategories, key = { (cat, sub) -> "sub_${cat.name}_$sub" }) { (cat, sub) ->
                    val checked = sub in pickedSubcategories && (focusedCategory == null || focusedCategory == cat)
                    MultiSubcategoryRow(
                        categoryLabel = cat.displayName,
                        subcategory = sub,
                        checked = checked,
                        onToggle = {
                            val validExisting = pickedSubcategories.filter { it in ServiceCatalog.subcategoriesFor(cat) }.toSet()
                            focusedCategory = cat
                            pickedSubcategories = if (checked) validExisting - sub else validExisting + sub
                        }
                    )
                }
            }
            if (matchingCategories.isEmpty() && matchingSubcategories.isEmpty()) {
                item { NoMatches(search) }
            }
        } else {
            items(ServiceCategory.entries, key = { it.name }) { cat ->
                CategoryPickerRow(
                    category = cat,
                    selected = initialCategory == cat,
                    count = ServiceCatalog.subcategoriesFor(cat).size,
                    onClick = {
                        if (focusedCategory != cat) {
                            pickedSubcategories = pickedSubcategories.filter { it in ServiceCatalog.subcategoriesFor(cat) }.toSet()
                        }
                        focusedCategory = cat
                    }
                )
            }
        }
    }
}

/**
 * Searchable single-selection modal for choosing a main category and concrete subcategory.
 */
@Composable
fun SingleCategorySubcategoryPickerDialog(
    initialCategory: ServiceCategory?,
    initialSubcategory: String?,
    allowClearAll: Boolean,
    onSelect: (category: ServiceCategory?, subcategory: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var focusedCategory by remember { mutableStateOf<ServiceCategory?>(initialCategory) }

    val matchingSubcategories = remember(search, focusedCategory) {
        if (search.isBlank()) {
            focusedCategory?.let { cat -> ServiceCatalog.subcategoriesFor(cat).map { cat to it } }.orEmpty()
        } else {
            ServiceCatalog.searchSubcategories(search, focusedCategory)
        }
    }

    val matchingCategories = remember(search) {
        val clean = search.trim().lowercase()
        ServiceCategory.entries.filter { cat ->
            clean.isBlank() ||
                cat.displayName.lowercase().contains(clean) ||
                cat.subtitle.lowercase().contains(clean) ||
                ServiceCatalog.subcategoriesFor(cat).any { it.lowercase().contains(clean) }
        }
    }

    PickerSheet(
        title = focusedCategory?.displayName ?: "Избор на категория и подкатегория",
        subtitle = if (focusedCategory != null) {
            "Изберете конкретна подкатегория (${ServiceCatalog.subcategoriesFor(focusedCategory!!).size})"
        } else {
            "Над ${ServiceCatalog.allSubcategoriesCount()} конкретни дейности"
        },
        onDismiss = onDismiss,
        onBack = if (focusedCategory != null) {
            { focusedCategory = null }
        } else {
            null
        },
        search = search,
        onSearchChange = { search = it },
        searchPlaceholder = "Търсене на професия, дейност или ремонт…",
        searchTag = "catalog_picker_search"
    ) {
        if (allowClearAll && focusedCategory == null && search.isBlank()) {
            item {
                OptionRow(
                    text = "Всички категории и подкатегории",
                    selected = initialCategory == null,
                    onClick = {
                        onSelect(null, null)
                        onDismiss()
                    }
                )
            }
        }

        if (focusedCategory != null) {
            val activeCat = focusedCategory!!
            if (allowClearAll && search.isBlank()) {
                item {
                    OptionRow(
                        text = "Цялата категория: ${activeCat.displayName}",
                        selected = initialCategory == activeCat && initialSubcategory.isNullOrBlank(),
                        onClick = {
                            onSelect(activeCat, null)
                            onDismiss()
                        }
                    )
                }
            }
            items(matchingSubcategories, key = { (cat, sub) -> "${cat.name}_$sub" }) { (cat, sub) ->
                val selected = initialCategory == cat && initialSubcategory.equals(sub, ignoreCase = true)
                SubcategoryRowItem(
                    categoryLabel = null,
                    subcategory = sub,
                    selected = selected,
                    onClick = {
                        onSelect(cat, sub)
                        onDismiss()
                    }
                )
            }
        } else if (search.isNotBlank()) {
            items(matchingCategories, key = { "cat_${it.name}" }) { cat ->
                CategoryPickerRow(
                    category = cat,
                    selected = initialCategory == cat,
                    count = ServiceCatalog.subcategoriesFor(cat).size,
                    onClick = { focusedCategory = cat }
                )
            }
            if (matchingSubcategories.isNotEmpty()) {
                item { ResultsLabel("Намерени подкатегории (${matchingSubcategories.size})") }
                items(matchingSubcategories, key = { (cat, sub) -> "sub_${cat.name}_$sub" }) { (cat, sub) ->
                    val selected = initialCategory == cat && initialSubcategory.equals(sub, ignoreCase = true)
                    SubcategoryRowItem(
                        categoryLabel = cat.displayName,
                        subcategory = sub,
                        selected = selected,
                        onClick = {
                            onSelect(cat, sub)
                            onDismiss()
                        }
                    )
                }
            }
            if (matchingCategories.isEmpty() && matchingSubcategories.isEmpty()) {
                item { NoMatches(search) }
            }
        } else {
            items(ServiceCategory.entries, key = { it.name }) { cat ->
                CategoryPickerRow(
                    category = cat,
                    selected = initialCategory == cat,
                    count = ServiceCatalog.subcategoriesFor(cat).size,
                    onClick = { focusedCategory = cat }
                )
            }
        }
    }
}

/**
 * Multi-selection searchable catalog dialog used during registration and profile editing.
 */
@Composable
fun MultiCategorySubcategoryPickerDialog(
    selectedCategories: Set<ServiceCategory>,
    selectedSubcategories: Set<String>,
    onConfirm: (Set<ServiceCategory>, Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var focusedCategory by remember { mutableStateOf<ServiceCategory?>(null) }
    var pickedCategories by remember { mutableStateOf(selectedCategories) }
    var pickedSubcategories by remember { mutableStateOf(selectedSubcategories) }

    val matchingSubcategories = remember(search, focusedCategory) {
        if (search.isBlank()) {
            focusedCategory?.let { cat -> ServiceCatalog.subcategoriesFor(cat).map { cat to it } }.orEmpty()
        } else {
            ServiceCatalog.searchSubcategories(search, focusedCategory)
        }
    }

    PickerSheet(
        title = focusedCategory?.displayName ?: "Сфери на дейност и подкатегории",
        subtitle = "Избрани категории: ${pickedCategories.size}, дейности: ${pickedSubcategories.size}",
        onDismiss = onDismiss,
        onBack = if (focusedCategory != null) {
            { focusedCategory = null }
        } else {
            null
        },
        search = search,
        onSearchChange = { search = it },
        searchPlaceholder = "Търсене на професия, дейност или умение…",
        searchTag = "catalog_multi_category_search",
        selection = if (pickedCategories.isNotEmpty() || pickedSubcategories.isNotEmpty()) {
            {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    AppTextButton(
                        text = "Изчисти избора",
                        onClick = {
                            pickedCategories = emptySet()
                            pickedSubcategories = emptySet()
                        },
                        leadingIcon = Icons.Rounded.DeleteSweep
                    )
                }
            }
        } else {
            null
        },
        footer = {
            AppOutlinedButton(
                text = "Отказ",
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            AppButton(
                text = "Потвърди избора",
                onClick = {
                    onConfirm(pickedCategories, pickedSubcategories)
                    onDismiss()
                },
                modifier = Modifier
                    .weight(1.4f)
                    .tagIf("confirm_multi_catalog_btn")
            )
        }
    ) {
        if (focusedCategory != null) {
            val activeCat = focusedCategory!!
            val catSelected = activeCat in pickedCategories
            item {
                MultiSubcategoryRow(
                    categoryLabel = null,
                    subcategory = "Включете основната категория: ${activeCat.displayName}",
                    checked = catSelected,
                    emphasized = true,
                    onToggle = {
                        pickedCategories = if (catSelected) pickedCategories - activeCat else pickedCategories + activeCat
                    }
                )
            }
            items(matchingSubcategories, key = { (cat, sub) -> "${cat.name}_$sub" }) { (cat, sub) ->
                val isPicked = sub in pickedSubcategories
                MultiSubcategoryRow(
                    categoryLabel = null,
                    subcategory = sub,
                    checked = isPicked,
                    onToggle = {
                        if (isPicked) {
                            pickedSubcategories = pickedSubcategories - sub
                        } else {
                            pickedSubcategories = pickedSubcategories + sub
                            pickedCategories = pickedCategories + cat
                        }
                    }
                )
            }
        } else if (search.isNotBlank()) {
            items(matchingSubcategories, key = { (cat, sub) -> "search_${cat.name}_$sub" }) { (cat, sub) ->
                val isPicked = sub in pickedSubcategories
                MultiSubcategoryRow(
                    categoryLabel = cat.displayName,
                    subcategory = sub,
                    checked = isPicked,
                    onToggle = {
                        if (isPicked) {
                            pickedSubcategories = pickedSubcategories - sub
                        } else {
                            pickedSubcategories = pickedSubcategories + sub
                            pickedCategories = pickedCategories + cat
                        }
                    }
                )
            }
            if (matchingSubcategories.isEmpty()) {
                item { NoMatches(search) }
            }
        } else {
            items(ServiceCategory.entries, key = { it.name }) { cat ->
                val isCatSelected = cat in pickedCategories
                val pickedCountInCat = ServiceCatalog.subcategoriesFor(cat).count { it in pickedSubcategories }
                MultiCategoryRow(
                    category = cat,
                    checked = isCatSelected,
                    pickedCount = pickedCountInCat,
                    total = ServiceCatalog.subcategoriesFor(cat).size,
                    onToggle = {
                        pickedCategories = if (isCatSelected) pickedCategories - cat else pickedCategories + cat
                    },
                    onOpen = { focusedCategory = cat }
                )
            }
        }
    }
}

/**
 * Place picker. Without a search it lists the areas, then the places around [contextPlace]
 * (or the first chosen place): that city and its districts, the rest of its province and the
 * nearest regional centres, then everything else in titled sections. Search accepts Cyrillic and
 * Latin letters ("varna", "plovdiv"). A village missing from the catalogue can be added by typing
 * its name.
 */
@Composable
fun CityPickerDialog(
    selectedCities: Set<String>,
    multiSelect: Boolean,
    includeAllOption: Boolean,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    contextPlace: String? = null
) {
    var search by remember { mutableStateOf("") }
    var currentSelection by remember { mutableStateOf(selectedCities) }

    val anchor = remember {
        contextPlace?.takeIf { it.isNotBlank() && !BulgarianLocations.isArea(it) }
            ?: selectedCities.firstOrNull { it.isNotBlank() && !BulgarianLocations.isArea(it) }
    }
    val anchorCity = remember(anchor) { anchor?.let { BulgarianLocations.cityOf(it) }.orEmpty() }
    val areas = remember(includeAllOption) {
        if (includeAllOption) BulgarianLocations.areaLabels
        else BulgarianLocations.areaLabels.filter { it != ServiceCatalog.ALL_LOCATIONS }
    }
    val sections = remember(anchor) { BulgarianLocations.browseSections(anchor) }
    val listed = remember(sections, areas) { (areas + sections.flatMap { it.labels }).toSet() }
    // Chosen places the catalogue does not list: typed earlier or saved by an older version.
    val unlisted = remember(currentSelection, listed) {
        currentSelection.filter { it.isNotBlank() && it !in listed }
    }
    val results = remember(search, anchor, areas) {
        if (search.isBlank()) {
            emptyList()
        } else {
            BulgarianLocations.search(search, anchor).filter { !BulgarianLocations.isArea(it) || it in areas }
        }
    }
    val typedPlace = remember(search, results, currentSelection) {
        BulgarianLocations.customPlaceOrNull(search)?.takeIf { typed ->
            results.none { it.equals(typed, ignoreCase = true) } && typed !in currentSelection
        }
    }

    val onPick: (String) -> Unit = { city ->
        if (!multiSelect) {
            onConfirm(setOf(city))
            onDismiss()
        } else {
            val picked = city in currentSelection
            currentSelection = if (city == ServiceCatalog.NATIONWIDE) {
                if (picked) emptySet() else setOf(ServiceCatalog.NATIONWIDE)
            } else {
                val withoutNationwide = currentSelection - ServiceCatalog.NATIONWIDE
                if (picked) withoutNationwide - city else withoutNationwide + city
            }
        }
    }

    PickerSheet(
        title = if (multiSelect) "Изберете населени места и райони" else "Изберете населено място",
        subtitle = when {
            multiSelect && currentSelection.isNotEmpty() -> "Избрани: ${currentSelection.size}"
            anchorCity.isNotEmpty() -> "Първо са местата около $anchorCity"
            else -> null
        },
        onDismiss = onDismiss,
        search = search,
        onSearchChange = { search = it },
        searchPlaceholder = "Град, район или село (и на латиница)…",
        searchTag = "city_picker_search",
        footer = if (multiSelect) {
            {
                AppOutlinedButton(
                    text = "Отказ",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = "Готово (${currentSelection.size})",
                    onClick = {
                        onConfirm(currentSelection)
                        onDismiss()
                    },
                    enabled = currentSelection.isNotEmpty(),
                    modifier = Modifier
                        .weight(1.3f)
                        .tagIf("city_picker_done_btn")
                )
            }
        } else {
            null
        }
    ) {
        if (search.isBlank()) {
            items(areas, key = { it }) { city ->
                PlaceRow(city, city in currentSelection, multiSelect, onPick)
            }
            if (unlisted.isNotEmpty()) {
                item(key = "header:selected") { ResultsLabel("Вашият избор") }
                items(unlisted, key = { it }) { city ->
                    PlaceRow(city, city in currentSelection, multiSelect, onPick)
                }
            }
            sections.forEach { section ->
                item(key = "header:${section.title}") { ResultsLabel(section.title) }
                items(section.labels, key = { it }) { city ->
                    PlaceRow(city, city in currentSelection, multiSelect, onPick)
                }
            }
        } else {
            items(results, key = { it }) { city ->
                PlaceRow(city, city in currentSelection, multiSelect, onPick)
            }
            if (typedPlace != null) {
                item(key = "add:$typedPlace") {
                    AddTypedPlaceRow(
                        name = typedPlace,
                        onClick = {
                            onPick(typedPlace)
                            search = ""
                        }
                    )
                }
            }
            if (results.isEmpty() && typedPlace == null) {
                item(key = "none") { NoMatches(search) }
            }
        }
    }
}

@Composable
private fun PlaceRow(city: String, picked: Boolean, multiSelect: Boolean, onPick: (String) -> Unit) {
    val isArea = BulgarianLocations.isArea(city)
    val detail = BulgarianLocations.describe(city)
    if (multiSelect) {
        MultiSubcategoryRow(
            categoryLabel = detail,
            subcategory = city,
            checked = picked,
            emphasized = isArea,
            onToggle = { onPick(city) }
        )
    } else {
        SubcategoryRowItem(
            categoryLabel = detail,
            subcategory = city,
            selected = picked,
            leadingIcon = if (isArea) Icons.Rounded.Public else Icons.Rounded.LocationOn,
            onClick = { onPick(city) }
        )
    }
}

/** "Добави „…“" row for a place that is not in the catalogue. */
@Composable
private fun AddTypedPlaceRow(name: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.sm))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .tagIf("city_picker_add_typed"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Добави „$name“",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Ако населеното място липсва в списъка",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ───────────────────────── Shared picker chrome ───────────────────────── */

/**
 * Full-screen picker: header with back/close, search, an optional selection strip, the list and
 * an optional action row. With a category open, system Back returns to the category list.
 */
@Composable
private fun PickerSheet(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    search: String,
    onSearchChange: (String) -> Unit,
    searchPlaceholder: String,
    onBack: (() -> Unit)? = null,
    backTag: String? = null,
    searchTag: String? = null,
    selection: (@Composable () -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    FullScreenDialog(onDismissRequest = onDismiss) {
        if (onBack != null) {
            BackHandler(onBack = onBack)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.tagIf(backTag)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад към категориите")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Затвори")
                    }
                }

                AppSearchField(
                    value = search,
                    onValueChange = onSearchChange,
                    placeholder = searchPlaceholder,
                    inputTag = searchTag,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                selection?.invoke()

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )

                if (footer != null) {
                    HairlineDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = footer
                    )
                }
            }
        }
    }
}

/** One-line strip of the picked items with remove buttons and a clear-all action. */
@Composable
private fun SelectedChipsStrip(
    label: String,
    items: List<String>,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    clearTag: String?
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            AppTextButton(
                text = "Изчисти избора",
                onClick = onClearAll,
                leadingIcon = Icons.Rounded.DeleteSweep,
                modifier = Modifier.tagIf(clearTag)
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(items, key = { it }) { sub ->
                AppFilterChip(
                    selected = true,
                    onClick = { onRemove(sub) },
                    label = sub,
                    trailingIcon = Icons.Rounded.Close,
                    modifier = Modifier.semantics { contentDescription = "Премахни $sub" }
                )
            }
        }
    }
}

@Composable
private fun ResultsLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun NoMatches(query: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Няма резултати за „${query.trim()}“",
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "Опитайте с друга дума или по-кратко търсене.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A whole-scope choice such as "all categories"; picking it closes the picker. */
@Composable
private fun OptionRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (selected) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.extended.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CategoryPickerRow(
    category: ServiceCategory,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (selected) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.extended.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = category, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "$count конкретни подкатегории",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Category row of the multi-select catalog: the checkbox picks the category, the row opens it. */
@Composable
private fun MultiCategoryRow(
    category: ServiceCategory,
    checked: Boolean,
    pickedCount: Int,
    total: Int,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    val active = checked || pickedCount > 0
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(Radius.md),
        color = if (active) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.extended.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 2.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics { contentDescription = category.displayName }
            )
            CategoryEmblem(category = category, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (pickedCount > 0) {
                        "Избрани подкатегории: $pickedCount от $total"
                    } else {
                        "$total подкатегории"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Отвори подкатегориите",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Single-choice row; picking it closes the picker. */
@Composable
private fun SubcategoryRowItem(
    categoryLabel: String?,
    subcategory: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.sm))
            .background(if (selected) MaterialTheme.extended.offerContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subcategory,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            )
            if (!categoryLabel.isNullOrBlank()) {
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Checkbox row used for every multi-select list (subcategories, cities). */
@Composable
private fun MultiSubcategoryRow(
    categoryLabel: String?,
    subcategory: String,
    checked: Boolean,
    onToggle: () -> Unit,
    emphasized: Boolean = false
) {
    val shape = RoundedCornerShape(Radius.sm)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (checked) MaterialTheme.extended.offerContainer else Color.Transparent)
            .then(
                if (emphasized && !checked) {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
                } else {
                    Modifier
                }
            )
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = 52.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(6.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = subcategory,
                style = if (emphasized) {
                    MaterialTheme.typography.titleSmall
                } else {
                    MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            )
            if (!categoryLabel.isNullOrBlank()) {
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

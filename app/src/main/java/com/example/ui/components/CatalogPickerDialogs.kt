package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.BULGARIAN_CITIES
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory

/**
 * Searchable multi-selection modal for choosing one or more subcategories under a category
 * (for listing creation/editing as well as Explore filtering).
 */
@OptIn(ExperimentalLayoutApi::class)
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (focusedCategory != null) {
                            IconButton(
                                onClick = { focusedCategory = null },
                                modifier = Modifier.testTag("multi_picker_back_categories")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Назад към категориите"
                                )
                            }
                        }
                        Column {
                            Text(
                                text = focusedCategory?.displayName ?: "Избор на категория и подкатегории",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (focusedCategory != null) {
                                    "Отметнете една или няколко услуги (${pickedSubcategories.size} избрани)"
                                } else {
                                    "Над ${ServiceCatalog.allSubcategoriesCount()} конкретни дейности"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Затвори")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Търсене на професия, дейност или ремонт") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Изчисти търсенето")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_multi_picker_search")
                )

                if (pickedSubcategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Избрани услуги (${pickedSubcategories.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { pickedSubcategories = emptySet() },
                            modifier = Modifier.testTag("clear_selected_subcategories_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Изчисти избора")
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        pickedSubcategories.toList().forEach { sub ->
                            InputChip(
                                selected = true,
                                onClick = { pickedSubcategories = pickedSubcategories - sub },
                                label = { Text(sub, style = MaterialTheme.typography.labelSmall) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Премахни $sub",
                                        modifier = Modifier.size(14.dp)
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (allowClearAll && focusedCategory == null && search.isBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (initialCategory == null && pickedSubcategories.isEmpty()) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onConfirm(null, emptySet())
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Всички категории и подкатегории",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    if (initialCategory == null && pickedSubcategories.isEmpty()) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (focusedCategory != null) {
                        val activeCat = focusedCategory!!
                        if (allowClearAll && search.isBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (pickedSubcategories.isEmpty()) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onConfirm(activeCat, emptySet())
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Цялата категория: ${activeCat.displayName}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (pickedSubcategories.isEmpty()) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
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
                            item {
                                Text(
                                    text = "Намерени подкатегории (${matchingSubcategories.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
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

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Отказ")
                    }
                    Button(
                        onClick = {
                            onConfirm(focusedCategory, pickedSubcategories)
                            onDismiss()
                        },
                        enabled = allowClearAll || pickedSubcategories.isNotEmpty() || focusedCategory == ServiceCategory.OTHER,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1.45f)
                            .testTag("confirm_multi_subcategories_btn")
                    ) {
                        val confirmLabel = when {
                            pickedSubcategories.isNotEmpty() -> "Потвърди избора (${pickedSubcategories.size})"
                            focusedCategory != null && allowClearAll -> "Покажи категорията"
                            else -> "Потвърди избора"
                        }
                        Text(confirmLabel)
                    }
                }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (focusedCategory != null) {
                            IconButton(onClick = { focusedCategory = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Назад към категориите"
                                )
                            }
                        }
                        Column {
                            Text(
                                text = focusedCategory?.displayName ?: "Избор на категория и подкатегория",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (focusedCategory != null) {
                                    "Изберете конкретна подкатегория (${ServiceCatalog.subcategoriesFor(focusedCategory!!).size})"
                                } else {
                                    "Над ${ServiceCatalog.allSubcategoriesCount()} конкретни дейности"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Затвори")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Търсене на професия, дейност или ремонт") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Изчисти търсенето")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_picker_search")
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (allowClearAll && focusedCategory == null && search.isBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (initialCategory == null) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(null, null)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Всички категории и подкатегории",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    if (initialCategory == null) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (focusedCategory != null) {
                        val activeCat = focusedCategory!!
                        if (allowClearAll && search.isBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (initialCategory == activeCat && initialSubcategory.isNullOrBlank()) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelect(activeCat, null)
                                            onDismiss()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Цялата категория: ${activeCat.displayName}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (initialCategory == activeCat && initialSubcategory.isNullOrBlank()) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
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
                            item {
                                Text(
                                    text = "Намерени подкатегории (${matchingSubcategories.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (focusedCategory != null) {
                            IconButton(onClick = { focusedCategory = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад към категориите")
                            }
                        }
                        Column {
                            Text(
                                text = focusedCategory?.displayName ?: "Сфери на дейност и подкатегории",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Избрани категории: ${pickedCategories.size}, дейности: ${pickedSubcategories.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Затвори")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Търсене на професия, дейност или умение") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Изчисти търсенето")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (pickedCategories.isNotEmpty() || pickedSubcategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                pickedCategories = emptySet()
                                pickedSubcategories = emptySet()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Изчисти избора")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (focusedCategory != null) {
                        val activeCat = focusedCategory!!
                        val catSelected = activeCat in pickedCategories
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (catSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        pickedCategories = if (catSelected) pickedCategories - activeCat else pickedCategories + activeCat
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (catSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Включете основната категория: ${activeCat.displayName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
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
                    } else {
                        items(ServiceCategory.entries, key = { it.name }) { cat ->
                            val isCatSelected = cat in pickedCategories
                            val pickedCountInCat = ServiceCatalog.subcategoriesFor(cat).count { it in pickedSubcategories }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCatSelected || pickedCountInCat > 0) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { focusedCategory = cat }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            pickedCategories = if (isCatSelected) pickedCategories - cat else pickedCategories + cat
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isCatSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                            contentDescription = cat.displayName,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = if (pickedCountInCat > 0) {
                                                "Избрани подкатегории: $pickedCountInCat от ${ServiceCatalog.subcategoriesFor(cat).size}"
                                            } else {
                                                "${ServiceCatalog.subcategoriesFor(cat).size} подкатегории"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = "Отвори подкатегориите",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Отказ")
                    }
                    Button(
                        onClick = {
                            onConfirm(pickedCategories, pickedSubcategories)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Потвърди избора")
                    }
                }
            }
        }
    }
}

@Composable
fun CityPickerDialog(
    selectedCities: Set<String>,
    multiSelect: Boolean,
    includeAllOption: Boolean,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var currentSelection by remember { mutableStateOf(selectedCities) }

    val availableCities = remember(includeAllOption) {
        if (includeAllOption) BULGARIAN_CITIES
        else BULGARIAN_CITIES.filter { it != ServiceCatalog.ALL_LOCATIONS }
    }
    val filteredCities = remember(search, availableCities) {
        val clean = search.trim().lowercase()
        availableCities.filter { clean.isBlank() || it.lowercase().contains(clean) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (multiSelect) "Изберете населени места и райони" else "Изберете населено място",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Затвори")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Търсене на град или район") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCities, key = { it }) { city ->
                        val picked = city in currentSelection
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!multiSelect) {
                                        onConfirm(setOf(city))
                                        onDismiss()
                                    } else {
                                        currentSelection = if (city == ServiceCatalog.NATIONWIDE) {
                                            if (picked) emptySet() else setOf(ServiceCatalog.NATIONWIDE)
                                        } else {
                                            val withoutNationwide = currentSelection - ServiceCatalog.NATIONWIDE
                                            if (picked) withoutNationwide - city else withoutNationwide + city
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (multiSelect) {
                                        if (picked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank
                                    } else {
                                        Icons.Filled.LocationOn
                                    },
                                    contentDescription = null,
                                    tint = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = city,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (!multiSelect && picked) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (multiSelect) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Отказ")
                        }
                        Button(
                            onClick = {
                                onConfirm(currentSelection)
                                onDismiss()
                            },
                            enabled = currentSelection.isNotEmpty(),
                            modifier = Modifier.weight(1.3f)
                        ) {
                            Text("Готово (${currentSelection.size})")
                        }
                    }
                }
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
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "$count конкретни подкатегории",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SubcategoryRowItem(
    categoryLabel: String?,
    subcategory: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subcategory,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                )
                if (!categoryLabel.isNullOrBlank()) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MultiSubcategoryRow(
    categoryLabel: String?,
    subcategory: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subcategory,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                    )
                )
                if (!categoryLabel.isNullOrBlank()) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

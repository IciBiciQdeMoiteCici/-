package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.BULGARIAN_CITIES
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.formatDaysFull
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedListingStatus
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.SingleCategoryMultiSubcategoryPickerDialog
import com.example.ui.components.VibrantGradientButton
import com.example.ui.components.categoryIcon
import com.example.ui.theme.CreateAccent
import com.example.ui.theme.CreateContainer
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.SuccessGreen

private const val NATIONWIDE_LABEL = ServiceCatalog.NATIONWIDE

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateServiceScreen(
    editingService: ServiceListing?,
    defaultCity: String,
    defaultPhone: String = "",
    userCustomServices: List<String> = emptyList(),
    isSaving: Boolean,
    onSave: (
        existingId: String?,
        ownerCities: List<String>,
        ownerPhone: String,
        title: String,
        listingType: ListingType,
        category: ServiceCategory,
        subcategories: List<String>,
        customCategory: String,
        pricingType: PricingType,
        description: String,
        tags: List<String>,
        galleryImages: List<String>,
        basicTitle: String,
        basicDesc: String,
        basicPriceBgn: Int,
        basicDays: Int,
        standardTitle: String,
        standardDesc: String,
        standardPriceBgn: Int,
        standardDays: Int,
        premiumTitle: String,
        premiumDesc: String,
        premiumPriceBgn: Int,
        premiumDays: Int,
        listingStatus: ListingStatus,
        onSavedReset: () -> Unit
    ) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val initialCities = remember(defaultCity, editingService?.id) {
        val existing = editingService?.resolvedCities().orEmpty()
        when {
            existing.isNotEmpty() -> existing
            defaultCity.isNotBlank() && defaultCity != ServiceCatalog.ALL_LOCATIONS -> listOf(defaultCity)
            else -> listOf("София")
        }
    }
    val initialPhone = remember(defaultPhone, editingService?.id) {
        editingService?.ownerPhone?.takeIf { it.isNotBlank() }
            ?: defaultPhone.trim()
    }

    var listingType by remember {
        mutableStateOf(
            editingService?.let { ListingType.fromKey(it.listingType) } ?: ListingType.OFFER
        )
    }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ServiceCategory.CONSTRUCTION) }
    var selectedSubcategories by remember { mutableStateOf<List<String>>(emptyList()) }
    var customCategory by remember { mutableStateOf("") }
    var pricingType by remember { mutableStateOf(PricingType.TOTAL) }
    var listingStatus by remember { mutableStateOf(ListingStatus.ACTIVE) }
    var isNationwide by remember(editingService?.id) { mutableStateOf(NATIONWIDE_LABEL in initialCities) }
    var selectedCities by remember(editingService?.id) {
        mutableStateOf(if (NATIONWIDE_LABEL in initialCities) emptyList() else initialCities)
    }
    var contactPhone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var description by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var galleryImages by remember { mutableStateOf<List<String>>(emptyList()) }

    var basicPrice by remember { mutableStateOf("50") }
    var basicDays by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showCategoryPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }

    LaunchedEffect(editingService?.id) {
        if (editingService != null) {
            listingType = ListingType.fromKey(editingService.listingType)
            title = editingService.title
            category = ServiceCategory.fromKey(editingService.category)
            selectedSubcategories = editingService.resolvedSubcategories()
            customCategory = editingService.customCategory
            pricingType = editingService.resolvedPricingType()
            listingStatus = editingService.resolvedListingStatus()
            val existingCities = editingService.resolvedCities()
            isNationwide = NATIONWIDE_LABEL in existingCities
            selectedCities = if (isNationwide) emptyList() else existingCities.ifEmpty { listOf("София") }
            contactPhone = editingService.ownerPhone.ifBlank { defaultPhone.trim() }
            description = editingService.description
            tagsInput = editingService.tags.joinToString(", ")
            galleryImages = editingService.galleryImages
            basicPrice = editingService.basicPriceBgn.toString()
            basicDays = if (editingService.basicDays > 0) editingService.basicDays.toString() else ""
        }
    }

    val quickCities = remember {
        BULGARIAN_CITIES.filter {
            it != ServiceCatalog.ALL_LOCATIONS && it != NATIONWIDE_LABEL
        }.take(12)
    }
    val quickSubcategories = remember(category) {
        ServiceCatalog.subcategoriesFor(category).take(8)
    }
    val isRequest = listingType == ListingType.REQUEST

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (onBack != null) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Редакция на обява",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CreateContainer,
                    border = BorderStroke(1.dp, CreateAccent.copy(alpha = 0.26f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isRequest) "Публикувайте заявка за услуга" else "Предложете вашата услуга",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CreateAccent
                        )
                        Text(
                            text = if (isRequest) {
                                "Опишете ясно какво търсите, изберете категория, бюджет и телефон за контакт."
                            } else {
                                "Посочете категория, подкатегория, цена и телефон, за да ви намират клиенти."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                ListingTypeSectionSwitcher(
                    selected = listingType,
                    onSelect = { next ->
                        listingType = next
                        validationError = null
                    }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            if (it.length <= 120) title = it
                            validationError = null
                        },
                        label = {
                            Text(if (isRequest) "Каква услуга търсите?" else "Заглавие на услугата")
                        },
                        placeholder = {
                            Text(
                                if (isRequest) "Например: Търся майстор за плочки в баня"
                                else "Например: Монтаж на гипсокартон и шпакловка"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_title_input")
                    )

                    Text(
                        text = "Категория и конкретни подкатегории",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        onClick = { showCategoryPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = CreateContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, CreateAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_category_picker_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                tint = CreateAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (selectedSubcategories.isNotEmpty()) {
                                        "Избрани подкатегории (${selectedSubcategories.size}): ${selectedSubcategories.joinToString(", ")}"
                                    } else {
                                        "Натиснете за търсене и избор на една или няколко подкатегории"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedSubcategories.isNotEmpty()) CreateAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Избери категория и подкатегории",
                                tint = CreateAccent
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ServiceCategory.entries, key = { it.name }) { cat ->
                            val selected = category == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (category != cat) {
                                        category = cat
                                        val validForNewCategory = ServiceCatalog.subcategoriesFor(cat).toSet()
                                        selectedSubcategories = selectedSubcategories.filter { it in validForNewCategory }
                                    }
                                    validationError = null
                                },
                                shape = RoundedCornerShape(999.dp),
                                label = { Text(cat.displayName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.Check else categoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CreateAccent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White
                                ),
                                modifier = Modifier.testTag("create_cat_${cat.name}")
                            )
                        }
                    }

                    if (selectedSubcategories.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CreateContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, CreateAccent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_selected_subcategories_box")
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
                                        text = "Избрани услуги (${selectedSubcategories.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = CreateAccent
                                    )
                                    TextButton(
                                        onClick = { selectedSubcategories = emptyList() },
                                        modifier = Modifier.testTag("create_clear_subcategories_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteSweep,
                                            contentDescription = null,
                                            tint = CreateAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Изчисти избора", color = CreateAccent)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    selectedSubcategories.forEach { sub ->
                                        InputChip(
                                            selected = true,
                                            onClick = { selectedSubcategories = selectedSubcategories - sub },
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

                    if (quickSubcategories.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Бърз избор на една или няколко подкатегории",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickSubcategories.forEach { sub ->
                                    val isPicked = selectedSubcategories.any { it.equals(sub, ignoreCase = true) }
                                    FilterChip(
                                        selected = isPicked,
                                        onClick = {
                                            selectedSubcategories = if (isPicked) {
                                                selectedSubcategories.filterNot { it.equals(sub, ignoreCase = true) }
                                            } else {
                                                (selectedSubcategories + sub).distinct().take(25)
                                            }
                                            validationError = null
                                        },
                                        leadingIcon = if (isPicked) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(sub) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CreateAccent,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White
                                        )
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showCategoryPicker = true },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                ) {
                                    Icon(Icons.Filled.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Всички подкатегории (${ServiceCatalog.subcategoriesFor(category).size})")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = category == ServiceCategory.OTHER) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customCategory,
                                onValueChange = {
                                    if (it.length <= 60) customCategory = it
                                    validationError = null
                                },
                                label = { Text("Ваша персонализирана категория") },
                                placeholder = { Text("Например: Монтаж на климатик или триизмерно принтиране") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_custom_cat_input")
                            )
                            if (userCustomServices.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    userCustomServices.forEach { preset ->
                                        FilterChip(
                                            selected = customCategory == preset,
                                            onClick = { customCategory = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Населени места и райони на обслужване",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val nationwideBg by animateColorAsState(
                            targetValue = if (isNationwide) CreateAccent else MaterialTheme.colorScheme.surfaceContainerLowest,
                            animationSpec = tween(120),
                            label = "nationwide_bg"
                        )
                        val nationwideFg by animateColorAsState(
                            targetValue = if (isNationwide) Color.White else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(120),
                            label = "nationwide_fg"
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = nationwideBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isNationwide) CreateAccent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = if (isNationwide) 3.dp else 0.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    isNationwide = !isNationwide
                                    if (isNationwide) selectedCities = emptyList()
                                    validationError = null
                                }
                                .testTag("create_city_nationwide")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isNationwide) Icons.Filled.CheckCircle else Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = if (isNationwide) Color.White else CreateAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = NATIONWIDE_LABEL,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isNationwide) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = nationwideFg
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showCityPicker = true },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 42.dp)
                                .testTag("create_city_search_dialog_btn")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Всички градове и райони")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickCities.forEach { itemCity ->
                            val selected = !isNationwide && itemCity in selectedCities
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) CreateAccent else MaterialTheme.colorScheme.surfaceContainerLowest,
                                animationSpec = tween(120),
                                label = "city_chip_bg_$itemCity"
                            )
                            val chipFg by animateColorAsState(
                                targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                animationSpec = tween(120),
                                label = "city_chip_fg_$itemCity"
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = chipBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CreateAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        isNationwide = false
                                        selectedCities = if (itemCity in selectedCities) {
                                            selectedCities - itemCity
                                        } else {
                                            selectedCities + itemCity
                                        }
                                        validationError = null
                                    }
                                    .testTag("create_city_$itemCity")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.Check else Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = itemCity,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = chipFg
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isNationwide || selectedCities.isNotEmpty(),
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(100))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CreateContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, CreateAccent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_selected_cities_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isNationwide) {
                                        "Избран обхват: $NATIONWIDE_LABEL"
                                    } else {
                                        "Избрани населени места: ${selectedCities.joinToString(", ")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = CreateAccent
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val removable = if (isNationwide) listOf(NATIONWIDE_LABEL) else selectedCities
                                    removable.forEach { chosen ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    if (chosen == NATIONWIDE_LABEL) {
                                                        isNationwide = false
                                                    } else {
                                                        selectedCities = selectedCities - chosen
                                                    }
                                                }
                                                .testTag("remove_city_$chosen")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = chosen,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Премахни $chosen",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = {
                            if (it.length <= 30) contactPhone = it
                            validationError = null
                        },
                        label = { Text("Телефонен номер за връзка (задължително)") },
                        placeholder = { Text("Например: +359 888 123 456") },
                        supportingText = {
                            Text("Номерът ще бъде видим в тази обява, за да се свързват с вас директно.")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_phone_input")
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            if (it.length <= 2000) description = it
                            validationError = null
                        },
                        label = { Text(if (isRequest) "Подробно описание на задачата" else "Подробно описание на услугата") },
                        placeholder = {
                            Text(
                                if (isRequest) "Опишете обема на работата, адреса и важните изисквания"
                                else "Опишете какво включва услугата, материалите и начина на работа"
                            )
                        },
                        minLines = 3,
                        maxLines = 7,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_desc_input")
                    )

                    PhotoPickerSection(
                        images = galleryImages,
                        onImagesChanged = { galleryImages = it },
                        title = "Снимки",
                        subtitle = if (isRequest) {
                            "До 4 примерни снимки по желание"
                        } else {
                            "До 4 снимки от ваши завършени проекти"
                        }
                    )
                }
            }

            item {
                val parsedDaysPreview = basicDays.trim().toIntOrNull() ?: 0
                val parsedPricePreview = basicPrice.trim().toIntOrNull() ?: 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isRequest) "Начин на ценообразуване, бюджет и срок" else "Начин на ценообразуване, цена и срок",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )

                        PricingTypeSelector(
                            selected = pricingType,
                            onSelect = { pricingType = it; validationError = null }
                        )

                        OutlinedTextField(
                            value = basicPrice,
                            onValueChange = { basicPrice = it.filter(Char::isDigit).take(6); validationError = null },
                            label = {
                                Text(
                                    when {
                                        isRequest && pricingType == PricingType.HOURLY -> "Бюджет в евро на час"
                                        isRequest -> "Общ бюджет в евро"
                                        pricingType == PricingType.HOURLY -> "Цена в евро на час"
                                        else -> "Обща цена в евро"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("basic_price_input")
                        )

                        OutlinedTextField(
                            value = basicDays,
                            onValueChange = { basicDays = it.filter(Char::isDigit).take(3); validationError = null },
                            label = { Text(if (isRequest) "Желан срок в дни по избор" else "Срок за изпълнение в дни по избор") },
                            placeholder = { Text("Оставете празно за: По договорка") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            trailingIcon = {
                                if (basicDays.isNotEmpty()) {
                                    IconButton(
                                        onClick = { basicDays = "" },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Изчисти срока",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("basic_days_input")
                        )

                        if (parsedPricePreview > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isRequest) {
                                        "Обявен бюджет: $parsedPricePreview ${pricingType.unitLabel}"
                                    } else {
                                        "Обявена цена: $parsedPricePreview ${pricingType.unitLabel}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        val hasExplicitDays = parsedDaysPreview > 0
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasExplicitDays) {
                                CreateContainer.copy(alpha = 0.65f)
                            } else {
                                SuccessGreen.copy(alpha = 0.12f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (hasExplicitDays) {
                                    CreateAccent.copy(alpha = 0.25f)
                                } else {
                                    SuccessGreen.copy(alpha = 0.30f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasExplicitDays) Icons.Filled.Schedule else Icons.Filled.AllInclusive,
                                    contentDescription = null,
                                    tint = if (hasExplicitDays) CreateAccent else Color(0xFF047857),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (hasExplicitDays) {
                                        if (isRequest) {
                                            "Желан срок за изпълнение: ${formatDaysFull(parsedDaysPreview)}"
                                        } else {
                                            "Срок за изпълнение: ${formatDaysFull(parsedDaysPreview)}"
                                        }
                                    } else {
                                        "По договорка без фиксиран срок"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (hasExplicitDays) MaterialTheme.colorScheme.onSurface else Color(0xFF047857)
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Ключови думи, разделени със запетая") },
                    placeholder = {
                        Text(
                            if (isRequest) "Например: спешно, център, с фактура"
                            else "Например: шпакловка, плочки, с гаранция"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_tags_input")
                )
            }

            if (editingService != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Статус на обявата",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ListingStatus.entries.forEach { statusOption ->
                                    val isSelected = listingStatus == statusOption
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { listingStatus = statusOption },
                                        label = { Text(statusOption.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CreateAccent,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                val ctaLabel = when {
                    editingService != null -> "Запази промените"
                    isRequest -> "Публикувай заявка"
                    else -> "Публикувай услуга"
                }
                VibrantGradientButton(
                    text = ctaLabel,
                    onClick = {
                        val cleanTitle = title.trim()
                        val cleanDesc = description.trim()
                        val cleanCustomCat = if (category == ServiceCategory.OTHER) customCategory.trim() else ""
                        val cleanSubcategories = selectedSubcategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        val bPrice = basicPrice.toIntOrNull() ?: 0
                        val bDays = basicDays.trim().toIntOrNull() ?: 0
                        val effectiveCities = if (isNationwide) listOf(NATIONWIDE_LABEL) else selectedCities
                        val cleanPhone = contactPhone.trim()
                        val phoneDigits = cleanPhone.count { it.isDigit() }

                        when {
                            cleanTitle.length < 5 ->
                                validationError = "Заглавието трябва да е поне 5 символа."
                            category == ServiceCategory.OTHER && cleanCustomCat.length < 2 && cleanSubcategories.isEmpty() ->
                                validationError = "Въведете наименование за персонализираната категория или изберете подкатегория."
                            category != ServiceCategory.OTHER && cleanSubcategories.isEmpty() ->
                                validationError = "Изберете поне една подкатегория за вашата обява."
                            effectiveCities.isEmpty() ->
                                validationError = "Изберете поне едно населено място или опцията Цяла България."
                            phoneDigits < 9 ->
                                validationError = "Въведете валиден телефонен номер за връзка (поне 9 цифри)."
                            cleanDesc.length < 10 ->
                                validationError = "Описанието трябва да е поне 10 символа."
                            bPrice !in 1..100000 ->
                                validationError = if (isRequest) {
                                    "Бюджетът трябва да е между 1 и 100 000 евро."
                                } else {
                                    "Цената трябва да е между 1 и 100 000 евро."
                                }
                            basicDays.isNotBlank() && bDays !in 0..365 ->
                                validationError = "Срокът може да е между 1 и 365 дни или празно поле за по договорка."
                            else -> {
                                val parsedTags = tagsInput.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .take(10)
                                val label = if (isRequest) "Ориентировъчен бюджет" else pricingType.displayName
                                val summary = if (isRequest) "Бюджет и желан срок по заявката" else "Цена и срок за изпълнение"
                                onSave(
                                    editingService?.id,
                                    effectiveCities,
                                    cleanPhone,
                                    cleanTitle,
                                    listingType,
                                    category,
                                    cleanSubcategories,
                                    cleanCustomCat,
                                    pricingType,
                                    cleanDesc,
                                    parsedTags,
                                    galleryImages,
                                    label,
                                    summary,
                                    bPrice,
                                    bDays,
                                    label,
                                    summary,
                                    bPrice,
                                    bDays,
                                    label,
                                    summary,
                                    bPrice,
                                    bDays,
                                    if (editingService != null) listingStatus else ListingStatus.ACTIVE
                                ) {
                                    if (editingService == null) {
                                        title = ""
                                        description = ""
                                        tagsInput = ""
                                        customCategory = ""
                                        selectedSubcategories = emptyList()
                                        galleryImages = emptyList()
                                        basicPrice = "50"
                                        basicDays = ""
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    isLoading = isSaving,
                    loadingText = "Публикуване",
                    leadingIcon = Icons.Filled.Check,
                    height = 54.dp,
                    cornerRadius = 18.dp,
                    gradientColors = listOf(CreateAccent, ExploreAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_service_btn")
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showCategoryPicker) {
        SingleCategoryMultiSubcategoryPickerDialog(
            initialCategory = category,
            initialSubcategories = selectedSubcategories.toSet(),
            allowClearAll = false,
            onConfirm = { pickedCategory, pickedSubs ->
                if (pickedCategory != null) {
                    category = pickedCategory
                }
                val validSet = ServiceCatalog.subcategoriesFor(category).toSet()
                selectedSubcategories = pickedSubs.filter { it in validSet }.take(25)
                validationError = null
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = if (isNationwide) setOf(NATIONWIDE_LABEL) else selectedCities.toSet(),
            multiSelect = true,
            includeAllOption = false,
            onConfirm = { picked ->
                if (NATIONWIDE_LABEL in picked) {
                    isNationwide = true
                    selectedCities = emptyList()
                } else {
                    isNationwide = false
                    selectedCities = picked.toList()
                }
                validationError = null
            },
            onDismiss = { showCityPicker = false }
        )
    }
}

@Composable
private fun PricingTypeSelector(
    selected: PricingType,
    onSelect: (PricingType) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < 300.dp
        if (stackVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PricingType.entries.forEach { option ->
                    PricingTypeOptionCard(
                        option = option,
                        selected = selected == option,
                        onClick = { onSelect(option) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PricingType.entries.forEach { option ->
                    PricingTypeOptionCard(
                        option = option,
                        selected = selected == option,
                        onClick = { onSelect(option) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PricingTypeOptionCard(
    option: PricingType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CreateAccent else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) CreateAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag("pricing_type_${option.name}")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = option.displayName,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ListingTypeSectionSwitcher(
    selected: ListingType,
    onSelect: (ListingType) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidth = maxWidth
        val isNarrow = availableWidth < 330.dp
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isNarrow) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionSwitchPill(
                        label = "Предлагам услуга",
                        icon = Icons.Filled.WorkOutline,
                        selected = selected == ListingType.OFFER,
                        fontSizeSp = 13f,
                        onClick = { onSelect(ListingType.OFFER) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_type_offer")
                    )
                    SectionSwitchPill(
                        label = "Търся услуга",
                        icon = Icons.Filled.Search,
                        selected = selected == ListingType.REQUEST,
                        fontSizeSp = 13f,
                        onClick = { onSelect(ListingType.REQUEST) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_type_request")
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionSwitchPill(
                        label = "Предлагам услуга",
                        icon = Icons.Filled.WorkOutline,
                        selected = selected == ListingType.OFFER,
                        fontSizeSp = if (availableWidth < 360.dp) 12f else 13f,
                        onClick = { onSelect(ListingType.OFFER) },
                        modifier = Modifier
                            .weight(1.12f)
                            .testTag("create_type_offer")
                    )
                    SectionSwitchPill(
                        label = "Търся услуга",
                        icon = Icons.Filled.Search,
                        selected = selected == ListingType.REQUEST,
                        fontSizeSp = if (availableWidth < 360.dp) 12f else 13f,
                        onClick = { onSelect(ListingType.REQUEST) },
                        modifier = Modifier
                            .weight(0.88f)
                            .testTag("create_type_request")
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionSwitchPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    fontSizeSp: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) CreateAccent else Color.Transparent,
        animationSpec = tween(120),
        label = "section_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(120),
        label = "section_pill_fg"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = fontSizeSp.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

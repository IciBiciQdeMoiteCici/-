package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ListingType
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.ui.components.BULGARIAN_CITIES
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.VibrantGradientButton
import com.example.ui.components.categoryIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateServiceScreen(
    editingService: ServiceListing?,
    defaultCity: String,
    defaultPhone: String = "",
    userCustomServices: List<String> = emptyList(),
    hasActiveSubscription: Boolean = true,
    onOpenSubscription: () -> Unit = {},
    isSaving: Boolean,
    onSave: (
        existingId: String?,
        ownerCity: String,
        ownerPhone: String,
        title: String,
        listingType: ListingType,
        category: ServiceCategory,
        customCategory: String,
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
        onSavedReset: () -> Unit
    ) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    if (editingService == null && !hasActiveSubscription) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("create_subscription_gate_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Нужен е активен абонамент",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "С неактивен абонамент можете свободно да разглеждате обяви и профили. За да публикувате нови обяви или заявки, активирайте безплатния пробен период или месечния абонамент (4,99 € / месец) в профила си.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    VibrantGradientButton(
                        text = "Активирай в Профил",
                        onClick = onOpenSubscription,
                        leadingIcon = Icons.Filled.WorkspacePremium,
                        height = 50.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_gate_go_profile_btn")
                    )
                }
            }
        }
        return
    }

    val initialCity = remember(defaultCity, editingService?.id) {
        editingService?.ownerCity?.takeIf { it.isNotBlank() }
            ?: defaultCity.takeIf { it != "Всички градове" }
            ?: "София"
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
    var customCategory by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(initialCity) }
    var contactPhone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var description by remember { mutableStateOf("") }
    var tagsInput by remember { mutableStateOf("") }
    var galleryImages by remember { mutableStateOf<List<String>>(emptyList()) }

    var basicPrice by remember { mutableStateOf("50") }
    var basicDays by remember { mutableStateOf("2") }

    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editingService?.id) {
        if (editingService != null) {
            listingType = ListingType.fromKey(editingService.listingType)
            title = editingService.title
            category = ServiceCategory.fromKey(editingService.category)
            customCategory = editingService.customCategory
            city = editingService.ownerCity.ifBlank { "София" }
            contactPhone = editingService.ownerPhone.ifBlank { defaultPhone.trim() }
            description = editingService.description
            tagsInput = editingService.tags.joinToString(", ")
            galleryImages = editingService.galleryImages
            basicPrice = editingService.basicPriceBgn.toString()
            basicDays = editingService.basicDays.toString()
        }
    }

    val publishCities = remember { BULGARIAN_CITIES.filter { it != "Всички градове" } }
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

            // Two Distinct Sections Switcher: Предлагам услуга | Търся услуга
            item {
                ListingTypeSectionSwitcher(
                    selected = listingType,
                    onSelect = { next ->
                        listingType = next
                        validationError = null
                    }
                )
            }

            // Section Context Banner with Smooth Directional Transition
            item {
                AnimatedContent(
                    targetState = listingType,
                    transitionSpec = {
                        val dir = if (targetState == ListingType.REQUEST) 1 else -1
                        (slideInHorizontally(tween(220)) { dir * it / 5 } + fadeIn(tween(220)))
                            .togetherWith(slideOutHorizontally(tween(180)) { -dir * it / 5 } + fadeOut(tween(180)))
                    },
                    label = "create_section_banner"
                ) { activeType ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (activeType == ListingType.OFFER) Icons.Filled.WorkOutline else Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (activeType == ListingType.OFFER) {
                                    "Публикувайте услуга, която предлагате — клиентите ще могат да поръчат директно."
                                } else {
                                    "Публикувайте какво търсите — специалистите ще ви изпратят оферта и цена."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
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
                                if (isRequest) "Напр. Търся майстор за плочки в баня"
                                else "Напр. Ремонт на баня или изработка на сайт"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_title_input")
                    )

                    Text("Категория", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ServiceCategory.entries, key = { it.name }) { cat ->
                            val selected = category == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    category = cat
                                    validationError = null
                                },
                                label = { Text(cat.shortName) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("create_cat_${cat.name}")
                            )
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
                                label = { Text("Ваша категория") },
                                placeholder = { Text("Напр. 3D принтиране, монтаж на климатик...") },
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

                    Text("Град", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(publishCities, key = { it }) { itemCity ->
                            FilterChip(
                                selected = city == itemCity,
                                onClick = { city = itemCity },
                                label = { Text(itemCity) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = {
                            if (it.length <= 30) contactPhone = it
                            validationError = null
                        },
                        label = { Text("Телефон за връзка (от акаунта)") },
                        placeholder = { Text("Напр. +359 888 123 456") },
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
                        label = { Text(if (isRequest) "Описание на задачата" else "Описание") },
                        placeholder = {
                            Text(
                                if (isRequest) "Опишете обема на работата, локацията и важните детайли..."
                                else "Какво включва услугата и как работите..."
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
                            "До 4 примерни снимки (по желание)"
                        } else {
                            "До 4 снимки от вашата работа"
                        }
                    )
                }
            }

            // Primary Price/Budget & Deadline Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isRequest) "Бюджет и желан срок" else "Цена и срок",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = basicPrice,
                                onValueChange = { basicPrice = it.filter(Char::isDigit).take(6); validationError = null },
                                label = { Text(if (isRequest) "Бюджет (€)" else "Цена (€)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("basic_price_input")
                            )
                            OutlinedTextField(
                                value = basicDays,
                                onValueChange = { basicDays = it.filter(Char::isDigit).take(3); validationError = null },
                                label = { Text(if (isRequest) "Желан срок (дни)" else "Срок (дни)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("basic_days_input")
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = tagsInput,
                    onValueChange = { tagsInput = it },
                    label = { Text("Ключови думи (по желание)") },
                    placeholder = {
                        Text(
                            if (isRequest) "напр. спешно, център, с фактура"
                            else "напр. шпакловка, плочки, с гаранция"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_tags_input")
                )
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
                        val bPrice = basicPrice.toIntOrNull() ?: 0
                        val bDays = basicDays.toIntOrNull() ?: 0

                        when {
                            cleanTitle.length < 5 ->
                                validationError = "Заглавието трябва да е поне 5 символа."
                            category == ServiceCategory.OTHER && cleanCustomCat.length < 2 ->
                                validationError = "Въведете име за категорията (поне 2 символа)."
                            cleanDesc.length < 10 ->
                                validationError = "Описанието трябва да е поне 10 символа."
                            bPrice !in 1..100000 ->
                                validationError = if (isRequest) {
                                    "Бюджетът трябва да е между 1 € и 100 000 €."
                                } else {
                                    "Цената трябва да е между 1 € и 100 000 €."
                                }
                            bDays !in 1..365 ->
                                validationError = "Срокът трябва да е между 1 и 365 дни."
                            else -> {
                                val parsedTags = tagsInput.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .take(10)
                                val label = if (isRequest) "Ориентировъчен бюджет" else "Услуга"
                                val summary = if (isRequest) "Бюджет и желан срок по заявката" else "Цена и срок за изпълнение"
                                onSave(
                                    editingService?.id,
                                    city,
                                    contactPhone.trim().ifBlank { defaultPhone.trim() },
                                    cleanTitle,
                                    listingType,
                                    category,
                                    cleanCustomCat,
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
                                    bDays
                                ) {
                                    if (editingService == null) {
                                        title = ""
                                        description = ""
                                        tagsInput = ""
                                        customCategory = ""
                                        galleryImages = emptyList()
                                        basicPrice = "50"
                                        basicDays = "2"
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isSaving,
                    isLoading = isSaving,
                    loadingText = "Публикуване...",
                    leadingIcon = Icons.Filled.Check,
                    height = 52.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_service_btn")
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ListingTypeSectionSwitcher(
    selected: ListingType,
    onSelect: (ListingType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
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
                onClick = { onSelect(ListingType.OFFER) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("create_type_offer")
            )
            SectionSwitchPill(
                label = "Търся услуга",
                icon = Icons.Filled.Search,
                selected = selected == ListingType.REQUEST,
                onClick = { onSelect(ListingType.REQUEST) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("create_type_request")
            )
        }
    }
}

@Composable
private fun SectionSwitchPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "section_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "section_pill_fg"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

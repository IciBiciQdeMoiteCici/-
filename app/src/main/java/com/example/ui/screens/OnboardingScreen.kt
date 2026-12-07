package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceCategory
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.components.BULGARIAN_CITIES
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.VibrantGradientButton
import com.example.ui.components.categoryIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    userEmail: String?,
    isSaving: Boolean,
    onCompleteOnboarding: (
        displayName: String,
        city: String,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        headline: String,
        bio: String,
        hourlyRateBgn: Int,
        portfolioDescription: String,
        portfolioImages: List<String>
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    if (step > 0) {
        BackHandler { step -= 1 }
    }

    val cities = remember { BULGARIAN_CITIES.filter { it != "Всички градове" } }
    var displayName by remember { mutableStateOf(initialProfile.displayName.ifBlank { "" }) }
    var city by remember { mutableStateOf(initialProfile.city.ifBlank { "София" }) }
    var phone by remember { mutableStateOf(initialProfile.phone.ifBlank { "+359 " }) }
    var phoneConfirmed by remember { mutableStateOf(initialProfile.phoneConfirmed) }
    var role by remember { mutableStateOf(UserRole.fromKey(initialProfile.role)) }

    val selectedCategories = remember {
        mutableStateListOf<ServiceCategory>().apply {
            initialProfile.interestedCategories.forEach { key ->
                ServiceCategory.entries.firstOrNull { it.name == key }?.let { add(it) }
            }
        }
    }
    val customServices = remember {
        mutableStateListOf<String>().apply {
            addAll(initialProfile.customServices)
        }
    }
    var customServiceDraft by remember { mutableStateOf("") }

    var headline by remember { mutableStateOf(initialProfile.headline) }
    var bio by remember { mutableStateOf(initialProfile.bio) }
    var hourlyRateText by remember {
        mutableStateOf(if (initialProfile.hourlyRateBgn > 0) initialProfile.hourlyRateBgn.toString() else "")
    }
    var portfolioDesc by remember { mutableStateOf(initialProfile.portfolioDescription) }
    var portfolioImages by remember { mutableStateOf(initialProfile.portfolioImages) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val orderedRoles = remember { listOf(UserRole.PROVIDER, UserRole.SEEKER, UserRole.BOTH) }
    val animatedProgress by animateFloatAsState(
        targetValue = (step + 1f) / totalSteps,
        animationSpec = tween(260),
        label = "onboarding_progress"
    )

    fun commitDraftCustomService() {
        val clean = customServiceDraft.trim()
        if (clean.length >= 2 && clean !in customServices && customServices.size < 12) {
            customServices.add(clean)
            if (ServiceCategory.OTHER !in selectedCategories) {
                selectedCategories.add(ServiceCategory.OTHER)
            }
            customServiceDraft = ""
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                validationError = null
                                step -= 1
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Назад")
                        }
                    } else {
                        TextButton(onClick = onSignOut, enabled = !isSaving) {
                            Text("Изход")
                        }
                    }

                    VibrantGradientButton(
                        text = if (step < totalSteps - 1) "Напред" else "Готово",
                        onClick = {
                            validationError = null
                            when (step) {
                                0 -> step = 1

                                1 -> {
                                    val cleanName = displayName.trim()
                                    val digits = phone.count { it.isDigit() }
                                    when {
                                        cleanName.length < 2 ->
                                            validationError = "Въведете име (поне 2 символа)."
                                        digits < 9 ->
                                            validationError = "Въведете валиден телефон (напр. +359 88 123 4567)."
                                        !phoneConfirmed ->
                                            validationError = "Потвърдете, че телефонният номер е актуален."
                                        else -> step = 2
                                    }
                                }

                                2 -> {
                                    commitDraftCustomService()
                                    if (selectedCategories.isEmpty() && customServices.isEmpty()) {
                                        validationError = "Изберете поне една категория или добавете услуга."
                                    } else {
                                        step = 3
                                    }
                                }

                                3 -> {
                                    val rate = (hourlyRateText.toIntOrNull() ?: 0).coerceIn(0, 5000)
                                    onCompleteOnboarding(
                                        displayName.trim(),
                                        city,
                                        phone.trim(),
                                        role,
                                        selectedCategories.toList(),
                                        customServices.toList(),
                                        headline.trim(),
                                        bio.trim(),
                                        rate,
                                        portfolioDesc.trim(),
                                        portfolioImages
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        isLoading = isSaving,
                        loadingText = "Запис...",
                        trailingIcon = if (step < totalSteps - 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Check,
                        height = 50.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_next_btn")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Настройка на профила",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "${step + 1} / $totalSteps",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(220)))
                            .togetherWith(
                                slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180))
                            )
                    },
                    label = "onboarding_step",
                    modifier = Modifier.weight(1f)
                ) { currentStep ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (currentStep) {
                            0 -> {
                                item {
                                    Text(
                                        text = "Как ще използвате УслугиБГ?",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                items(orderedRoles, key = { it.name }) { candidate ->
                                    val selected = role == candidate
                                    val icon = when (candidate) {
                                        UserRole.SEEKER -> Icons.Filled.Search
                                        UserRole.PROVIDER -> Icons.Filled.Work
                                        UserRole.BOTH -> Icons.Filled.Handshake
                                    }
                                    Card(
                                        onClick = { role = candidate },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLowest
                                            }
                                        ),
                                        border = BorderStroke(
                                            width = if (selected) 1.8.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_role_${candidate.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                                modifier = Modifier.size(44.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = candidate.displayName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                                )
                                                Text(
                                                    text = candidate.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                item {
                                    Text(
                                        text = "Основни данни",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                item {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { if (it.length <= 60) displayName = it; validationError = null },
                                        label = { Text("Име или фирма") },
                                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input")
                                    )
                                }

                                item {
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { if (it.length <= 30) phone = it; validationError = null },
                                        label = { Text("Телефон") },
                                        placeholder = { Text("+359 88 123 4567") },
                                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_phone_input")
                                    )
                                }

                                item {
                                    Surface(
                                        onClick = {
                                            phoneConfirmed = !phoneConfirmed
                                            validationError = null
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = phoneConfirmed,
                                                onCheckedChange = {
                                                    phoneConfirmed = it
                                                    validationError = null
                                                },
                                                modifier = Modifier.testTag("onboarding_phone_confirm_checkbox")
                                            )
                                            Text(
                                                text = "Потвърждавам, че телефонният номер е мой.",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text("Град", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(cities, key = { it }) { itemCity ->
                                            FilterChip(
                                                selected = city == itemCity,
                                                onClick = { city = itemCity },
                                                label = { Text(itemCity) }
                                            )
                                        }
                                    }
                                }
                            }

                            2 -> {
                                item {
                                    Text(
                                        text = if (role == UserRole.SEEKER) "Какви услуги търсите?" else "Изберете категории",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                item {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ServiceCategory.entries.forEach { cat ->
                                            val isPicked = cat in selectedCategories
                                            FilterChip(
                                                selected = isPicked,
                                                onClick = {
                                                    validationError = null
                                                    if (isPicked) selectedCategories.remove(cat)
                                                    else selectedCategories.add(cat)
                                                },
                                                label = { Text(cat.shortName) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = categoryIcon(cat),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                modifier = Modifier.testTag("onboarding_cat_${cat.name}")
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = "Друга услуга (по желание)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = customServiceDraft,
                                            onValueChange = { if (it.length <= 60) customServiceDraft = it },
                                            placeholder = { Text("Напр. монтаж на климатик...") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_custom_service_input")
                                        )
                                        Button(
                                            onClick = {
                                                commitDraftCustomService()
                                                validationError = null
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(54.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Добави")
                                        }
                                    }
                                }

                                if (customServices.isNotEmpty()) {
                                    item {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            customServices.forEach { itemName ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = itemName,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                        IconButton(
                                                            onClick = { customServices.remove(itemName) },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Close,
                                                                contentDescription = "Премахни",
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                item {
                                    Text(
                                        text = "Портфолио (по желание)",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Можете да попълните това и по-късно от профила си.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                item {
                                    OutlinedTextField(
                                        value = headline,
                                        onValueChange = { if (it.length <= 100) headline = it },
                                        label = { Text("Специализация") },
                                        placeholder = { Text("Напр. Майстор ремонти / Програмист") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                item {
                                    OutlinedTextField(
                                        value = bio,
                                        onValueChange = { if (it.length <= 500) bio = it },
                                        label = { Text("Кратко описание") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (role != UserRole.SEEKER) {
                                    item {
                                        OutlinedTextField(
                                            value = hourlyRateText,
                                            onValueChange = { hourlyRateText = it.filter(Char::isDigit).take(4) },
                                            label = { Text("Почасова ставка (€/час)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    item {
                                        OutlinedTextField(
                                            value = portfolioDesc,
                                            onValueChange = { if (it.length <= 800) portfolioDesc = it },
                                            label = { Text("Описание на портфолиото") },
                                            minLines = 2,
                                            maxLines = 4,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                item {
                                    PhotoPickerSection(
                                        images = portfolioImages,
                                        onImagesChanged = { portfolioImages = it },
                                        title = "Снимки за портфолио",
                                        subtitle = "До 4 снимки"
                                    )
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
                    }
                }
            }
        }
    }
}

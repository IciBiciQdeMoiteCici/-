package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.ChoiceCard
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.IconCircleButton
import com.example.ui.components.MultiCategorySubcategoryPickerDialog
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.PlaceQuickPicks
import com.example.ui.components.StepSectionLabel
import com.example.ui.components.WizardFooter
import com.example.ui.components.WizardHeader
import com.example.ui.components.categoryIcon
import com.example.ui.components.wizardStepTransform
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

private const val ONBOARDING_STEPS = 4

/**
 * The place onboarding starts with. A new account is created with "София" only because the
 * database needs some value; that placeholder is not the person's choice, so before onboarding
 * is completed the picker starts empty and they choose for themselves.
 */
internal fun onboardingStartCity(profile: UserProfile): String {
    if (!profile.onboardingCompleted) return ""
    val saved = BulgarianLocations.cleanLabel(profile.city)
    return saved.takeUnless { it.isEmpty() || BulgarianLocations.resolve(it).label == ServiceCatalog.ALL_LOCATIONS }.orEmpty()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    userEmail: String?,
    isSaving: Boolean,
    onCompleteOnboarding: (
        displayName: String,
        city: String,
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
    modifier: Modifier = Modifier,
    onDeleteAccount: () -> Unit = {}
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = ONBOARDING_STEPS

    var displayName by remember { mutableStateOf(initialProfile.displayName.ifBlank { "" }) }
    // Start empty for a new account: its stored "София" is a placeholder, not the person's choice.
    var city by remember { mutableStateOf(onboardingStartCity(initialProfile)) }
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

    var showCityPicker by remember { mutableStateOf(false) }
    var showCatalogPicker by remember { mutableStateOf(false) }

    val orderedRoles = remember { listOf(UserRole.PROVIDER, UserRole.SEEKER, UserRole.BOTH) }

    if (step > 0) {
        BackHandler {
            validationError = null
            step -= 1
        }
    }

    fun commitDraftCustomService() {
        val clean = customServiceDraft.trim()
        if (clean.length >= 2 && clean !in customServices && customServices.size < 30) {
            customServices.add(clean)
            if (selectedCategories.isEmpty()) {
                selectedCategories.add(ServiceCategory.OTHER)
            }
            customServiceDraft = ""
        }
    }

    // Same step rules and the same save call as before the redesign.
    val goNext: () -> Unit = {
        validationError = null
        when (step) {
            0 -> step = 1

            1 -> {
                val cleanName = displayName.trim()
                when {
                    cleanName.length < 2 ->
                        validationError = "Въведете вашето име или наименование на фирма (поне 2 символа)."
                    city.isBlank() ->
                        validationError = "Изберете населено място или обхват на работа."
                    else -> step = 2
                }
            }

            2 -> {
                commitDraftCustomService()
                if (selectedCategories.isEmpty() && customServices.isEmpty()) {
                    validationError = "Изберете поне една категория или добавете конкретна дейност."
                } else {
                    step = 3
                }
            }

            3 -> {
                val rate = (hourlyRateText.toIntOrNull() ?: 0).coerceIn(0, 5000)
                onCompleteOnboarding(
                    displayName.trim(),
                    city.trim(),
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
    }

    val reduced = LocalReducedMotion.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        WizardHeader(
            title = "Настройка на профила",
            stepIndex = step,
            total = totalSteps,
            headline = onboardingHeadline(step, role),
            hint = onboardingHint(step)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { wizardStepTransform(forward = targetState > initialState, reducedMotion = reduced) },
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                label = "onboarding_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Space.screen)
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Column(
                                modifier = Modifier.selectableGroup(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                orderedRoles.forEach { candidate ->
                                    val isSeeker = candidate == UserRole.SEEKER
                                    ChoiceCard(
                                        title = candidate.displayName,
                                        body = candidate.subtitle,
                                        icon = when (candidate) {
                                            UserRole.SEEKER -> Icons.Rounded.PersonSearch
                                            UserRole.PROVIDER -> Icons.Rounded.WorkOutline
                                            UserRole.BOTH -> Icons.Rounded.Handshake
                                        },
                                        selected = role == candidate,
                                        onClick = { role = candidate },
                                        accent = if (isSeeker) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                        container = if (isSeeker) MaterialTheme.extended.requestContainer else MaterialTheme.extended.offerContainer,
                                        modifier = Modifier.testTag("onboarding_role_${candidate.name}")
                                    )
                                }
                            }
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = "Влезли сте като $userEmail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            // Also for somebody who signed in only to look and does not want to go on.
                            AppTextButton(
                                text = "Изтриване на акаунта",
                                onClick = onDeleteAccount,
                                enabled = !isSaving,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .testTag("onboarding_delete_account")
                            )
                        }

                        1 -> {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {
                                    if (it.length <= 60) displayName = it
                                    validationError = null
                                },
                                label = { Text("Име или име на фирма") },
                                placeholder = { Text("Например: Иван Петров") },
                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(Radius.sm),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            StepSectionLabel("Населено място или район")
                            Surface(
                                onClick = { showCityPicker = true },
                                shape = RoundedCornerShape(Radius.md),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_city_picker_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (city.isBlank()) "Населено място" else "Избрано населено място",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = city.ifBlank { "Докоснете, за да изберете" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (city.isBlank()) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.testTag("onboarding_city_value")
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Търсене на населено място",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            PlaceQuickPicks(
                                selected = setOfNotNull(city.takeIf { it.isNotBlank() }),
                                anchor = city,
                                onPick = { picked ->
                                    city = picked
                                    validationError = null
                                },
                                leadingAreas = listOf(ServiceCatalog.NATIONWIDE, ServiceCatalog.REMOTE),
                                tagPrefix = "onboarding_city_",
                                onMore = { showCityPicker = true }
                            )
                        }

                        2 -> {
                            Surface(
                                onClick = { showCatalogPicker = true },
                                shape = RoundedCornerShape(Radius.md),
                                color = MaterialTheme.extended.offerContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_open_catalog_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Търсачка в пълния каталог (${ServiceCatalog.allSubcategoriesCount()} дейности)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.extended.onOfferContainer
                                        )
                                        Text(
                                            text = "Избрани категории: ${selectedCategories.size}, конкретни дейности: ${customServices.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Отвори каталога",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            StepSectionLabel("Основни категории")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ServiceCategory.entries.forEach { cat ->
                                    val isPicked = cat in selectedCategories
                                    AppFilterChip(
                                        selected = isPicked,
                                        onClick = {
                                            validationError = null
                                            if (isPicked) selectedCategories.remove(cat)
                                            else selectedCategories.add(cat)
                                        },
                                        label = cat.shortName,
                                        leadingIcon = if (isPicked) Icons.Rounded.Check else categoryIcon(cat),
                                        modifier = Modifier
                                            .semantics { contentDescription = cat.displayName }
                                            .testTag("onboarding_cat_${cat.name}")
                                    )
                                }
                            }

                            StepSectionLabel("Допълнителна дейност или умение (по желание)")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = customServiceDraft,
                                    onValueChange = { if (it.length <= 60) customServiceDraft = it },
                                    placeholder = { Text("Например: монтаж на климатик") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = {
                                        commitDraftCustomService()
                                        validationError = null
                                    }),
                                    shape = RoundedCornerShape(Radius.sm),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("onboarding_custom_service_input")
                                )
                                IconCircleButton(
                                    icon = Icons.Rounded.Add,
                                    contentDescription = "Добави дейност",
                                    onClick = {
                                        commitDraftCustomService()
                                        validationError = null
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    bordered = false,
                                    size = 52.dp,
                                    modifier = Modifier.testTag("onboarding_add_custom_service_btn")
                                )
                            }

                            if (customServices.isNotEmpty()) {
                                AppCard(
                                    color = MaterialTheme.extended.offerContainer,
                                    border = null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Избрани подкатегории и умения (${customServices.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.extended.onOfferContainer
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            customServices.toList().forEach { itemName ->
                                                AppFilterChip(
                                                    selected = true,
                                                    onClick = { customServices.remove(itemName) },
                                                    label = itemName,
                                                    trailingIcon = Icons.Rounded.Close,
                                                    modifier = Modifier.semantics { contentDescription = "Премахни $itemName" }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            OutlinedTextField(
                                value = headline,
                                onValueChange = { if (it.length <= 100) headline = it },
                                label = { Text("Специализация") },
                                placeholder = { Text("Например: Майстор за вътрешни ремонти") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(Radius.sm),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_headline_input")
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { if (it.length <= 500) bio = it },
                                label = { Text("Кратко описание на опита") },
                                supportingText = { LengthCounter(bio.length, 500) },
                                minLines = 3,
                                maxLines = 6,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(Radius.sm),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_bio_input")
                            )

                            if (role != UserRole.SEEKER) {
                                OutlinedTextField(
                                    value = hourlyRateText,
                                    onValueChange = { hourlyRateText = it.filter(Char::isDigit).take(4) },
                                    label = { Text("Ориентировъчна ставка на час в евро") },
                                    placeholder = { Text("Например: 25") },
                                    suffix = { Text("€ / час") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                    singleLine = true,
                                    shape = RoundedCornerShape(Radius.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_rate_input")
                                )
                                OutlinedTextField(
                                    value = portfolioDesc,
                                    onValueChange = { if (it.length <= 800) portfolioDesc = it },
                                    label = { Text("Описание на завършени проекти") },
                                    supportingText = { LengthCounter(portfolioDesc.length, 800) },
                                    minLines = 3,
                                    maxLines = 6,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                    shape = RoundedCornerShape(Radius.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_portfolio_desc_input")
                                )
                            }

                            PhotoPickerSection(
                                images = portfolioImages,
                                onImagesChanged = { portfolioImages = it },
                                title = "Снимки за портфолио",
                                subtitle = "До 4 снимки"
                            )
                        }
                    }
                }
            }
        }

        WizardFooter(validationError = validationError, errorTag = "onboarding_validation_error") {
            if (step > 0) {
                AppOutlinedButton(
                    text = "Назад",
                    onClick = {
                        validationError = null
                        step -= 1
                    },
                    enabled = !isSaving,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("onboarding_back_btn")
                )
            } else {
                AppTextButton(
                    text = "Изход",
                    onClick = onSignOut,
                    enabled = !isSaving,
                    modifier = Modifier.testTag("onboarding_signout_btn")
                )
            }
            val isLast = step >= totalSteps - 1
            AppButton(
                text = if (isLast) "Завърши регистрацията" else "Напред",
                onClick = goNext,
                enabled = !isSaving,
                loading = isSaving,
                loadingText = "Запазване…",
                leadingIcon = if (isLast) Icons.Rounded.Check else null,
                trailingIcon = if (isLast) null else Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier
                    .weight(if (step > 0) 0.58f else 1f)
                    .testTag("onboarding_next_btn")
            )
        }
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = setOfNotNull(city.takeIf { it.isNotBlank() }),
            multiSelect = false,
            includeAllOption = false,
            onConfirm = { picked ->
                picked.firstOrNull()?.let {
                    city = it
                    validationError = null
                }
            },
            onDismiss = { showCityPicker = false },
            contextPlace = city
        )
    }

    if (showCatalogPicker) {
        MultiCategorySubcategoryPickerDialog(
            selectedCategories = selectedCategories.toSet(),
            selectedSubcategories = customServices.toSet(),
            onConfirm = { pickedCats, pickedSubs ->
                selectedCategories.clear()
                selectedCategories.addAll(pickedCats)
                val customOnly = customServices.filter { existing ->
                    ServiceCategory.entries.none { cat -> existing in ServiceCatalog.subcategoriesFor(cat) }
                }
                customServices.clear()
                customServices.addAll((pickedSubs + customOnly).distinct().take(30))
                validationError = null
            },
            onDismiss = { showCatalogPicker = false }
        )
    }
}

private fun onboardingHeadline(step: Int, role: UserRole): String = when (step) {
    0 -> "Как ще използвате УслугиБГ?"
    1 -> "Основни данни и населено място"
    2 -> if (role == UserRole.SEEKER) "Какви услуги търсите?" else "Сфери на дейност и конкретни услуги"
    else -> "Представяне и портфолио (по желание)"
}

private fun onboardingHint(step: Int): String = when (step) {
    0 -> "Изберете основната си цел, за да подготвим профила ви по най-удобния начин."
    1 -> "Не се изисква телефонен номер при регистрация. Телефон можете да добавяте директно към обявите си."
    2 -> "Отворете пълния каталог, за да изберете конкретни дейности, или отбележете основните категории."
    else -> "Можете да попълните тази информация сега или по-късно от вашия профил."
}

@Composable
private fun LengthCounter(length: Int, max: Int) {
    Text(
        text = "$length / $max",
        textAlign = TextAlign.End,
        maxLines = 1,
        overflow = TextOverflow.Clip,
        modifier = Modifier.fillMaxWidth()
    )
}

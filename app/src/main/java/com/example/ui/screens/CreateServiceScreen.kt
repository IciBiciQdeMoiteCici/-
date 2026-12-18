package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.formatDaysFull
import com.example.data.remote.isValidWebsiteUrl
import com.example.data.remote.normalizeWebsiteUrl
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedListingStatus
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InfoRow
import com.example.ui.components.InlineMessage
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.PlaceQuickPicks
import com.example.ui.components.PillTone
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.SingleCategoryMultiSubcategoryPickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TagChip
import com.example.ui.components.ChoiceCard
import com.example.ui.components.RadioMark
import com.example.ui.components.StepSectionLabel
import com.example.ui.components.WizardFooter
import com.example.ui.components.WizardHeader
import com.example.ui.components.wizardStepTransform
import com.example.ui.components.formatEuro
import com.example.ui.components.hasDistinctPackages
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

private const val NATIONWIDE_LABEL = ServiceCatalog.NATIONWIDE

private enum class PublishStep { TYPE, CATEGORY, SUBCATEGORY, DETAILS, PHOTOS, LOCATION, PRICING, EXTRAS, REVIEW }

/** The field a validation message belongs to, so that field can show the error too. */
private enum class FormField {
    CUSTOM_CATEGORY, SUBCATEGORIES, COMPANY_NAME, TITLE, DESCRIPTION,
    CITIES, COMPANY_ADDRESS, COMPANY_WEBSITE, PHONE,
    PRICE, DAYS, STANDARD_PRICE, STANDARD_DAYS, PREMIUM_PRICE, PREMIUM_DAYS
}

private class FormIssue(val field: FormField, val message: String)

/**
 * Everything the publish form holds. The fields, defaults and limits are the ones the single-page
 * form had; only the packages and company fields are new, sent for offers or company listings.
 */
@Stable
private class PublishFormState(initialCities: List<String>, initialPhone: String) {
    var listingType by mutableStateOf(ListingType.OFFER)
    var companyName by mutableStateOf("")
    var companyAddress by mutableStateOf("")
    var companyWebsite by mutableStateOf("")
    var workingHours by mutableStateOf("")
    var title by mutableStateOf("")
    var category by mutableStateOf(ServiceCategory.CONSTRUCTION)
    var selectedSubcategories by mutableStateOf<List<String>>(emptyList())
    var customCategory by mutableStateOf("")
    var pricingType by mutableStateOf(PricingType.TOTAL)
    var listingStatus by mutableStateOf(ListingStatus.ACTIVE)
    var isNationwide by mutableStateOf(NATIONWIDE_LABEL in initialCities)
    var selectedCities by mutableStateOf(if (NATIONWIDE_LABEL in initialCities) emptyList() else initialCities)
    var contactPhone by mutableStateOf(initialPhone)
    var description by mutableStateOf("")
    var tagsInput by mutableStateOf("")
    var galleryImages by mutableStateOf<List<String>>(emptyList())
    var priceNegotiable by mutableStateOf(false)
    var basicPrice by mutableStateOf("50")
    var basicDays by mutableStateOf("")

    var packagesEnabled by mutableStateOf(false)
    var basicTitle by mutableStateOf("")
    var basicDesc by mutableStateOf("")
    var standardTitle by mutableStateOf("")
    var standardDesc by mutableStateOf("")
    var standardPrice by mutableStateOf("")
    var standardDays by mutableStateOf("")
    var premiumTitle by mutableStateOf("")
    var premiumDesc by mutableStateOf("")
    var premiumPrice by mutableStateOf("")
    var premiumDays by mutableStateOf("")

    val isRequest: Boolean get() = listingType == ListingType.REQUEST
    val isCompany: Boolean get() = listingType == ListingType.COMPANY
    val usePackages: Boolean get() = !isRequest && !(isCompany && priceNegotiable) && packagesEnabled

    fun cleanCompanyName() = companyName.trim()
    fun cleanCompanyAddress() = companyAddress.trim()
    fun cleanCompanyWebsite() = normalizeWebsiteUrl(companyWebsite)
    fun cleanWorkingHours() = workingHours.trim()
    fun cleanTitle() = title.trim()
    fun cleanDescription() = description.trim()
    fun cleanCustomCategory() = if (category == ServiceCategory.OTHER) customCategory.trim() else ""
    fun cleanSubcategories() = selectedSubcategories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    fun effectiveCities() = if (isNationwide) listOf(NATIONWIDE_LABEL) else selectedCities
    fun parsedTags() = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)

    fun loadFrom(service: ServiceListing, defaultPhone: String) {
        listingType = ListingType.fromKey(service.listingType)
        companyName = service.companyName
        companyAddress = service.companyAddress
        companyWebsite = service.companyWebsite
        workingHours = service.workingHours
        title = service.title
        category = ServiceCategory.fromKey(service.category)
        selectedSubcategories = service.resolvedSubcategories()
        customCategory = service.customCategory
        pricingType = service.resolvedPricingType()
        listingStatus = service.resolvedListingStatus()
        val existingCities = service.resolvedCities()
        isNationwide = NATIONWIDE_LABEL in existingCities
        // An old listing without places starts empty, so the owner picks instead of getting a default city.
        selectedCities = if (isNationwide) emptyList() else existingCities
        contactPhone = service.ownerPhone.ifBlank { defaultPhone.trim() }
        description = service.description
        tagsInput = service.tags.joinToString(", ")
        galleryImages = service.galleryImages
        priceNegotiable = listingType == ListingType.COMPANY && service.basicPriceBgn <= 0
        basicPrice = if (priceNegotiable) "" else service.basicPriceBgn.toString()
        basicDays = if (service.basicDays > 0) service.basicDays.toString() else ""
        if (!priceNegotiable && service.hasDistinctPackages()) {
            packagesEnabled = true
            basicTitle = service.basicTitle
            basicDesc = service.basicDesc
            standardTitle = service.standardTitle
            standardDesc = service.standardDesc
            standardPrice = service.standardPriceBgn.toString()
            standardDays = if (service.standardDays > 0) service.standardDays.toString() else ""
            premiumTitle = service.premiumTitle
            premiumDesc = service.premiumDesc
            premiumPrice = service.premiumPriceBgn.toString()
            premiumDays = if (service.premiumDays > 0) service.premiumDays.toString() else ""
        }
    }

    /** Three identical tiers are one price; they are saved the way a single price always was. */
    fun packagesDiffer(): Boolean {
        val basic = Triple(basicPrice.toIntOrNull() ?: 0, basicDays.trim().toIntOrNull() ?: 0, basicDesc.trim())
        val standard = Triple(standardPrice.toIntOrNull() ?: 0, standardDays.trim().toIntOrNull() ?: 0, standardDesc.trim())
        val premium = Triple(premiumPrice.toIntOrNull() ?: 0, premiumDays.trim().toIntOrNull() ?: 0, premiumDesc.trim())
        return standard != basic || premium != basic
    }

    fun setPackages(enabled: Boolean) {
        packagesEnabled = enabled
        if (enabled) {
            if (standardPrice.isBlank()) standardPrice = basicPrice
            if (premiumPrice.isBlank()) premiumPrice = basicPrice
            if (standardDays.isBlank()) standardDays = basicDays
            if (premiumDays.isBlank()) premiumDays = basicDays
        }
    }

    /** Same reset the single-page form did after a successful publish, plus the packages and company fields. */
    fun resetAfterPublish() {
        companyName = ""
        companyAddress = ""
        companyWebsite = ""
        workingHours = ""
        title = ""
        description = ""
        tagsInput = ""
        customCategory = ""
        selectedSubcategories = emptyList()
        galleryImages = emptyList()
        priceNegotiable = false
        basicPrice = "50"
        basicDays = ""
        packagesEnabled = false
        basicTitle = ""
        basicDesc = ""
        standardTitle = ""
        standardDesc = ""
        standardPrice = ""
        standardDays = ""
        premiumTitle = ""
        premiumDesc = ""
        premiumPrice = ""
        premiumDays = ""
    }

    /** The existing validation rules and messages, grouped by the step that owns each field. */
    fun issueFor(step: PublishStep): FormIssue? = when (step) {
        PublishStep.SUBCATEGORY -> when {
            category == ServiceCategory.OTHER && cleanCustomCategory().length < 2 && cleanSubcategories().isEmpty() ->
                FormIssue(
                    FormField.CUSTOM_CATEGORY,
                    "Въведете наименование за персонализираната категория или изберете подкатегория."
                )
            category != ServiceCategory.OTHER && cleanSubcategories().isEmpty() ->
                FormIssue(FormField.SUBCATEGORIES, "Изберете поне една подкатегория за вашата обява.")
            else -> null
        }
        PublishStep.DETAILS -> when {
            isCompany && cleanCompanyName().length < 2 ->
                FormIssue(FormField.COMPANY_NAME, "Въведете името на фирмата (поне 2 символа).")
            cleanTitle().length < 5 -> FormIssue(FormField.TITLE, "Заглавието трябва да е поне 5 символа.")
            cleanDescription().length < 10 -> FormIssue(FormField.DESCRIPTION, "Описанието трябва да е поне 10 символа.")
            else -> null
        }
        PublishStep.LOCATION -> when {
            effectiveCities().isEmpty() ->
                FormIssue(FormField.CITIES, "Изберете поне едно населено място или опцията Цяла България.")
            effectiveCities().size > ServiceCatalog.MAX_LISTING_PLACES ->
                FormIssue(FormField.CITIES, ServiceCatalog.TOO_MANY_PLACES_MESSAGE)
            isCompany && cleanCompanyAddress().length < 5 ->
                FormIssue(FormField.COMPANY_ADDRESS, "Въведете адрес на фирмата (поне 5 символа).")
            isCompany && !isValidWebsiteUrl(cleanCompanyWebsite()) ->
                FormIssue(FormField.COMPANY_WEBSITE, "Въведете валиден уебсайт (например https://firma.bg).")
            contactPhone.trim().count { it.isDigit() } < 9 ->
                FormIssue(FormField.PHONE, "Въведете валиден телефонен номер за връзка (поне 9 цифри).")
            else -> null
        }
        PublishStep.PRICING -> pricingIssue()
        else -> null
    }

    fun errorFor(step: PublishStep): String? = issueFor(step)?.message

    private fun pricingIssue(): FormIssue? {
        val bDays = basicDays.trim().toIntOrNull() ?: 0
        if (isCompany && priceNegotiable) {
            if (basicDays.isNotBlank() && bDays !in 0..365) {
                return FormIssue(FormField.DAYS, "Срокът може да е между 1 и 365 дни или празно поле за по договорка.")
            }
            return null
        }
        val bPrice = basicPrice.toIntOrNull() ?: 0
        if (bPrice !in 1..100000) {
            return FormIssue(
                FormField.PRICE,
                if (isRequest) "Бюджетът трябва да е между 1 и 100 000 евро."
                else "Цената трябва да е между 1 и 100 000 евро."
            )
        }
        if (basicDays.isNotBlank() && bDays !in 0..365) {
            return FormIssue(FormField.DAYS, "Срокът може да е между 1 и 365 дни или празно поле за по договорка.")
        }
        if (usePackages) {
            listOf(
                TierCheck("Стандартен", standardPrice, standardDays, FormField.STANDARD_PRICE, FormField.STANDARD_DAYS),
                TierCheck("Премиум", premiumPrice, premiumDays, FormField.PREMIUM_PRICE, FormField.PREMIUM_DAYS)
            ).forEach { tier ->
                if ((tier.price.toIntOrNull() ?: 0) !in 1..100000) {
                    return FormIssue(tier.priceField, "Цената на пакет „${tier.name}“ трябва да е между 1 и 100 000 евро.")
                }
                if (tier.days.isNotBlank() && (tier.days.trim().toIntOrNull() ?: 0) !in 0..365) {
                    return FormIssue(
                        tier.daysField,
                        "Срокът на пакет „${tier.name}“ може да е между 1 и 365 дни или празно поле за по договорка."
                    )
                }
            }
        }
        return null
    }

    private class TierCheck(
        val name: String,
        val price: String,
        val days: String,
        val priceField: FormField,
        val daysField: FormField
    )

    fun previewListing(isEditing: Boolean, ownerName: String): ServiceListing {
        val cities = effectiveCities()
        val tiers = usePackages && packagesDiffer()
        val bPrice = if (isCompany && priceNegotiable) 0 else (basicPrice.toIntOrNull() ?: 0)
        val bDays = basicDays.trim().toIntOrNull() ?: 0
        return ServiceListing(
            id = "preview",
            ownerName = ownerName,
            ownerCity = cities.firstOrNull().orEmpty(),
            ownerCities = cities,
            ownerPhone = contactPhone.trim(),
            companyName = if (isCompany) cleanCompanyName() else "",
            companyAddress = if (isCompany) cleanCompanyAddress() else "",
            companyWebsite = if (isCompany) cleanCompanyWebsite() else "",
            workingHours = if (isCompany) cleanWorkingHours() else "",
            title = cleanTitle(),
            listingType = listingType.name,
            category = category.name,
            subcategories = cleanSubcategories(),
            customCategory = cleanCustomCategory(),
            pricingType = pricingType.name,
            description = cleanDescription(),
            tags = parsedTags(),
            galleryImages = galleryImages,
            basicPriceBgn = bPrice,
            basicDays = bDays,
            basicDesc = if (tiers) basicDesc.trim() else "",
            standardDesc = if (tiers) standardDesc.trim() else "",
            premiumDesc = if (tiers) premiumDesc.trim() else "",
            standardPriceBgn = if (tiers) standardPrice.toIntOrNull() ?: 0 else bPrice,
            standardDays = if (tiers) standardDays.trim().toIntOrNull() ?: 0 else bDays,
            premiumPriceBgn = if (tiers) premiumPrice.toIntOrNull() ?: 0 else bPrice,
            premiumDays = if (tiers) premiumDays.trim().toIntOrNull() ?: 0 else bDays,
            listingStatus = (if (isEditing) listingStatus else ListingStatus.ACTIVE).name
        )
    }
}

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
        companyName: String,
        companyAddress: String,
        companyWebsite: String,
        workingHours: String,
        onSavedReset: () -> Unit
    ) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    ownerName: String = "",
    effectivePlan: SubscriptionPlan = SubscriptionPlan.BASIC,
    activeListingsCount: Int = 0,
    onUpgradePlan: (() -> Unit)? = null
) {
    val initialCities = remember(defaultCity, editingService?.id) {
        val existing = editingService?.resolvedCities().orEmpty()
        when {
            existing.isNotEmpty() -> existing
            defaultCity.isNotBlank() && defaultCity != ServiceCatalog.ALL_LOCATIONS -> listOf(defaultCity)
            else -> emptyList()
        }
    }
    val initialPhone = remember(defaultPhone, editingService?.id) {
        editingService?.ownerPhone?.takeIf { it.isNotBlank() }
            ?: defaultPhone.trim()
    }
    val form = remember {
        PublishFormState(initialCities, initialPhone).apply {
            editingService?.let { loadFrom(it, defaultPhone) }
        }
    }
    val isEditing = editingService != null
    val steps = PublishStep.entries
    val reviewIndex = PublishStep.REVIEW.ordinal
    // An edit opens on the summary; every step stays one tap away from there.
    var stepIndex by remember { mutableIntStateOf(if (editingService != null) reviewIndex else 0) }
    var furthestStep by remember { mutableIntStateOf(stepIndex) }
    var loadedEditId by remember { mutableStateOf(editingService?.id) }
    var issue by remember { mutableStateOf<FormIssue?>(null) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showCapLimitDialog by remember { mutableStateOf(false) }
    val step = steps[stepIndex]

    // The phone follows the profile exactly as the old keyed state did.
    LaunchedEffect(initialPhone) { form.contactPhone = initialPhone }

    LaunchedEffect(editingService?.id) {
        if (editingService != null && editingService.id != loadedEditId) {
            loadedEditId = editingService.id
            form.loadFrom(editingService, defaultPhone)
            stepIndex = reviewIndex
            furthestStep = reviewIndex
        }
    }

    val goTo: (Int) -> Unit = { target ->
        issue = null
        stepIndex = target.coerceIn(0, steps.lastIndex)
        furthestStep = maxOf(furthestStep, stepIndex)
    }
    val goBack: () -> Unit = { if (stepIndex > 0) goTo(stepIndex - 1) }
    val canJumpToReview = furthestStep >= reviewIndex
    val goForward: () -> Unit = {
        val error = form.issueFor(step)
        if (error != null) {
            issue = error
        } else {
            goTo(if (canJumpToReview) reviewIndex else stepIndex + 1)
        }
    }

    val performSave: (ListingStatus) -> Unit = { status ->
        val bPrice = if (form.isCompany && form.priceNegotiable) 0 else (form.basicPrice.toIntOrNull() ?: 0)
        val bDays = form.basicDays.trim().toIntOrNull() ?: 0
        val onReset: () -> Unit = {
            if (editingService == null) {
                form.resetAfterPublish()
                stepIndex = 0
                furthestStep = 0
            }
        }
        val savedCompanyName = if (form.isCompany) form.cleanCompanyName() else ""
        val savedCompanyAddress = if (form.isCompany) form.cleanCompanyAddress() else ""
        val savedCompanyWebsite = if (form.isCompany) form.cleanCompanyWebsite() else ""
        val savedWorkingHours = if (form.isCompany) form.cleanWorkingHours() else ""
        if (form.usePackages && form.packagesDiffer()) {
            onSave(
                editingService?.id,
                form.effectiveCities(),
                form.contactPhone.trim(),
                form.cleanTitle(),
                form.listingType,
                form.category,
                form.cleanSubcategories(),
                form.cleanCustomCategory(),
                form.pricingType,
                form.cleanDescription(),
                form.parsedTags(),
                form.galleryImages,
                form.basicTitle.trim(),
                form.basicDesc.trim(),
                bPrice,
                bDays,
                form.standardTitle.trim(),
                form.standardDesc.trim(),
                form.standardPrice.toIntOrNull() ?: 0,
                form.standardDays.trim().toIntOrNull() ?: 0,
                form.premiumTitle.trim(),
                form.premiumDesc.trim(),
                form.premiumPrice.toIntOrNull() ?: 0,
                form.premiumDays.trim().toIntOrNull() ?: 0,
                status,
                savedCompanyName,
                savedCompanyAddress,
                savedCompanyWebsite,
                savedWorkingHours,
                onReset
            )
        } else {
            val label = when {
                form.isRequest -> "Ориентировъчен бюджет"
                form.isCompany && form.priceNegotiable -> "По договаряне"
                else -> form.pricingType.displayName
            }
            val summary = when {
                form.isRequest -> "Бюджет и желан срок по заявката"
                form.isCompany && form.priceNegotiable -> "Цена и срок по индивидуална оферта"
                else -> "Цена и срок за изпълнение"
            }
            onSave(
                editingService?.id,
                form.effectiveCities(),
                form.contactPhone.trim(),
                form.cleanTitle(),
                form.listingType,
                form.category,
                form.cleanSubcategories(),
                form.cleanCustomCategory(),
                form.pricingType,
                form.cleanDescription(),
                form.parsedTags(),
                form.galleryImages,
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
                status,
                savedCompanyName,
                savedCompanyAddress,
                savedCompanyWebsite,
                savedWorkingHours,
                onReset
            )
        }
    }

    val submit: () -> Unit = submit@{
        val failing = steps.firstOrNull { form.errorFor(it) != null }
        if (failing != null) {
            goTo(failing.ordinal)
            issue = form.issueFor(failing)
            return@submit
        }
        val targetStatus = if (editingService != null) form.listingStatus else ListingStatus.ACTIVE
        val editingAlreadyActive = editingService?.resolvedListingStatus() == ListingStatus.ACTIVE
        if (targetStatus == ListingStatus.ACTIVE &&
            !SubscriptionPolicy.canPublishOrActivate(effectivePlan, activeListingsCount, editingAlreadyActive)
        ) {
            showCapLimitDialog = true
            return@submit
        }
        performSave(targetStatus)
    }

    // Step back inside the wizard first; from the first step (or the edit summary) leave as before.
    val exitHere = stepIndex == 0 || (isEditing && step == PublishStep.REVIEW)
    BackHandler(enabled = !exitHere) { goBack() }
    if (onBack != null) {
        BackHandler(enabled = exitHere, onBack = onBack)
    }

    val reduced = LocalReducedMotion.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Above the gesture bar on the edit route, above the keyboard when it is open. Under the
            // bottom bar (create tab) the bar's share is already consumed by the shell.
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        WizardHeader(
            title = if (isEditing) "Редакция на обява" else "Нова обява",
            stepIndex = stepIndex,
            total = steps.size,
            headline = stepHeadline(step, form.listingType, isEditing),
            hint = stepHint(step, form.listingType, isEditing, form.category),
            onBack = onBack,
            backTag = "create_back_btn"
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = stepIndex,
                transitionSpec = { wizardStepTransform(forward = targetState > initialState, reducedMotion = reduced) },
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                label = "publish_step"
            ) { target ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Space.screen)
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (steps[target]) {
                        PublishStep.TYPE -> TypeStep(
                            selected = form.listingType,
                            onSelect = {
                                form.listingType = it
                                issue = null
                            }
                        )
                        PublishStep.CATEGORY -> CategoryStep(form = form, onChanged = { issue = null })
                        PublishStep.SUBCATEGORY -> SubcategoryStep(
                            form = form,
                            userCustomServices = userCustomServices,
                            onOpenPicker = { showCategoryPicker = true },
                            onChangeCategory = { goTo(PublishStep.CATEGORY.ordinal) },
                            errorField = issue?.field,
                            onChanged = { issue = null }
                        )
                        PublishStep.DETAILS -> DetailsStep(form = form, errorField = issue?.field, onChanged = { issue = null })
                        PublishStep.PHOTOS -> PhotoPickerSection(
                            images = form.galleryImages,
                            onImagesChanged = { form.galleryImages = it },
                            title = "Снимки",
                            subtitle = when {
                                form.isRequest -> "До 4 примерни снимки по желание"
                                form.isCompany -> "До 4 снимки на обекта, офиса, екипа или проекти"
                                else -> "До 4 снимки от ваши завършени проекти"
                            },
                            coverLabel = "Корица"
                        )
                        PublishStep.LOCATION -> LocationStep(
                            form = form,
                            anchorPlace = defaultCity,
                            onOpenCityPicker = { showCityPicker = true },
                            errorField = issue?.field,
                            onChanged = { issue = null }
                        )
                        PublishStep.PRICING -> PricingStep(form = form, errorField = issue?.field, onChanged = { issue = null })
                        PublishStep.EXTRAS -> ExtrasStep(form = form, isEditing = isEditing)
                        PublishStep.REVIEW -> ReviewStep(
                            form = form,
                            isEditing = isEditing,
                            ownerName = editingService?.ownerName?.takeIf { it.isNotBlank() } ?: ownerName.trim(),
                            onEditStep = { goTo(it.ordinal) }
                        )
                    }
                }
            }
        }

        WizardFooter(validationError = issue?.message, errorTag = "create_validation_error") {
            if (stepIndex > 0) {
                AppOutlinedButton(
                    text = "Назад",
                    onClick = goBack,
                    enabled = !isSaving,
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("wizard_back_btn")
                )
            }
            if (step == PublishStep.REVIEW) {
                AppButton(
                    text = when {
                        isEditing -> "Запази промените"
                        form.isRequest -> "Публикувай заявка"
                        form.isCompany -> "Публикувай фирма"
                        else -> "Публикувай услуга"
                    },
                    onClick = submit,
                    enabled = !isSaving,
                    loading = isSaving,
                    loadingText = "Публикуване…",
                    leadingIcon = Icons.Rounded.Check,
                    tone = if (form.isRequest) ButtonTone.Secondary else ButtonTone.Primary,
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("publish_service_btn")
                )
            } else {
                AppButton(
                    text = if (canJumpToReview) "Към прегледа" else "Напред",
                    onClick = goForward,
                    enabled = !isSaving,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("wizard_next_btn")
                )
            }
        }
    }

    if (showCategoryPicker) {
        SingleCategoryMultiSubcategoryPickerDialog(
            initialCategory = form.category,
            initialSubcategories = form.selectedSubcategories.toSet(),
            allowClearAll = false,
            onConfirm = { pickedCategory, pickedSubs ->
                if (pickedCategory != null) {
                    form.category = pickedCategory
                }
                val validSet = ServiceCatalog.subcategoriesFor(form.category).toSet()
                form.selectedSubcategories = pickedSubs.filter { it in validSet }.take(25)
                issue = null
            },
            onDismiss = { showCategoryPicker = false }
        )
    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = if (form.isNationwide) setOf(NATIONWIDE_LABEL) else form.selectedCities.toSet(),
            multiSelect = true,
            includeAllOption = false,
            onConfirm = { picked ->
                if (NATIONWIDE_LABEL in picked) {
                    form.isNationwide = true
                    form.selectedCities = emptyList()
                } else {
                    form.isNationwide = false
                    form.selectedCities = picked.toList()
                }
                issue = null
            },
            onDismiss = { showCityPicker = false },
            contextPlace = form.selectedCities.firstOrNull() ?: defaultCity
        )
    }

    if (showCapLimitDialog) {
        val cap = effectivePlan.maxActiveListings ?: SubscriptionPlan.PRO.maxActiveListings ?: 3
        AlertDialog(
            onDismissRequest = { showCapLimitDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Достигнат лимит на активните обяви") },
            text = {
                Text(
                    "Текущият ви план (${effectivePlan.displayName}) позволява до $cap активни обяви едновременно " +
                        "(в момента имате $activeListingsCount активни). Можете да освободите място като спрете/изтриете стара обява, " +
                        "да запазите тази като спряна без да губите данни или да надградите плана."
                )
            },
            confirmButton = {
                if (onUpgradePlan != null) {
                    AppButton(
                        text = "Надгради плана",
                        onClick = {
                            showCapLimitDialog = false
                            onUpgradePlan()
                        },
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("cap_limit_upgrade_btn")
                    )
                }
            },
            dismissButton = {
                AppOutlinedButton(
                    text = "Запази като спряна",
                    onClick = {
                        showCapLimitDialog = false
                        form.listingStatus = ListingStatus.PAUSED
                        performSave(ListingStatus.PAUSED)
                    },
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("cap_limit_pause_btn")
                )
            }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Step copy
// ---------------------------------------------------------------------------------------------

private fun stepHeadline(step: PublishStep, listingType: ListingType, isEditing: Boolean): String = when (step) {
    PublishStep.TYPE -> "Какво публикувате?"
    PublishStep.CATEGORY -> when (listingType) {
        ListingType.REQUEST -> "Каква услуга търсите?"
        ListingType.COMPANY -> "Сфера на дейност"
        ListingType.OFFER -> "Какво предлагате?"
    }
    PublishStep.SUBCATEGORY -> when (listingType) {
        ListingType.REQUEST -> "Какво точно трябва да се свърши?"
        ListingType.COMPANY -> "Какви услуги предлага фирмата?"
        ListingType.OFFER -> "Какво точно предлагате?"
    }
    PublishStep.DETAILS -> if (listingType == ListingType.COMPANY) "Фирма и описание" else "Заглавие и описание"
    PublishStep.PHOTOS -> "Снимки"
    PublishStep.LOCATION -> if (listingType == ListingType.COMPANY) "Адрес, райони и контакт" else "Локация и контакт"
    PublishStep.PRICING -> if (listingType == ListingType.REQUEST) "Бюджет и срок" else "Цена и срок"
    PublishStep.EXTRAS -> if (isEditing) "Ключови думи и статус" else "Ключови думи"
    PublishStep.REVIEW -> "Преглед"
}

private fun stepHint(
    step: PublishStep,
    listingType: ListingType,
    isEditing: Boolean,
    category: ServiceCategory
): String = when (step) {
    PublishStep.TYPE -> "Изберете дали предлагате услуга, търсите изпълнител, или представяте фирма."
    PublishStep.CATEGORY -> if (listingType == ListingType.COMPANY) {
        "Изберете основната област, в която работи фирмата."
    } else {
        "Изберете областта, в която е услугата."
    }
    PublishStep.SUBCATEGORY -> when (listingType) {
        ListingType.REQUEST -> "Изберете една или няколко задачи от „${category.shortName}“."
        ListingType.COMPANY -> "Изберете една или няколко дейности от „${category.shortName}“, които фирмата извършва."
        ListingType.OFFER -> "Изберете една или няколко услуги от „${category.shortName}“, които извършвате."
    }
    PublishStep.DETAILS -> if (listingType == ListingType.COMPANY) {
        "Посочете името на фирмата, ясно заглавие и кратко представяне."
    } else {
        "Ясното заглавие и подробното описание печелят доверие."
    }
    PublishStep.PHOTOS -> when (listingType) {
        ListingType.REQUEST -> "Снимките помагат на изпълнителите да преценят задачата."
        ListingType.COMPANY -> "Покажете реални снимки на обекта, офиса, екипа или обекти."
        ListingType.OFFER -> "Покажете реални снимки от ваша работа. Първата става корица."
    }
    PublishStep.LOCATION -> when (listingType) {
        ListingType.REQUEST -> "Къде е задачата и на кой телефон да ви търсят."
        ListingType.COMPANY -> "Въведете адреса на фирмата, сайта, работното време и телефон за връзка."
        ListingType.OFFER -> "Къде работите и на кой телефон да ви търсят."
    }
    PublishStep.PRICING -> when (listingType) {
        ListingType.REQUEST -> "Посочете ориентировъчен бюджет и желан срок."
        ListingType.COMPANY -> "Посочете ориентировъчна цена или изберете цена по договаряне."
        ListingType.OFFER -> "Изберете как таксувате и посочете цена и срок."
    }
    PublishStep.EXTRAS -> if (listingType == ListingType.REQUEST) {
        "Думи, по които изпълнителите да откриват заявката."
    } else {
        "Думи, по които клиентите да откриват обявата."
    }
    PublishStep.REVIEW -> if (isEditing) {
        "Проверете промените и ги запазете."
    } else {
        "Вижте как ще изглежда обявата и я публикувайте."
    }
}

// ---------------------------------------------------------------------------------------------
// Steps
// ---------------------------------------------------------------------------------------------

@Composable
private fun TypeStep(
    selected: ListingType,
    onSelect: (ListingType) -> Unit
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ChoiceCard(
            title = "Предлагам услуга",
            body = "Публикувайте какво можете да свършите, с цена и срок за изпълнение.",
            icon = Icons.Rounded.WorkOutline,
            accent = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.extended.offerContainer,
            selected = selected == ListingType.OFFER,
            onClick = { onSelect(ListingType.OFFER) },
            modifier = Modifier.testTag("create_type_offer")
        )
        ChoiceCard(
            title = "Търся услуга",
            body = "Опишете задачата и бюджета си, за да ви открият подходящи изпълнители.",
            icon = Icons.Rounded.PersonSearch,
            accent = MaterialTheme.colorScheme.secondary,
            container = MaterialTheme.extended.requestContainer,
            selected = selected == ListingType.REQUEST,
            onClick = { onSelect(ListingType.REQUEST) },
            modifier = Modifier.testTag("create_type_request")
        )
        ChoiceCard(
            title = "За фирма",
            body = "Представете фирмата си с име, снимки, адрес, уебсайт, работно време и услуги.",
            icon = Icons.Rounded.Storefront,
            accent = MaterialTheme.extended.highlight,
            container = MaterialTheme.extended.highlightContainer,
            selected = selected == ListingType.COMPANY,
            onClick = { onSelect(ListingType.COMPANY) },
            modifier = Modifier.testTag("create_type_company")
        )
    }
}

@Composable
private fun CategoryStep(
    form: PublishFormState,
    onChanged: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // Two columns of wide tiles: every name fits on at most two lines and the grid is
        // shorter than three columns of tall tiles.
        val columns = if (maxWidth < 300.dp) 1 else 2
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ServiceCategory.entries.chunked(columns).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { cat ->
                        CategoryTile(
                            category = cat,
                            isSelected = form.category == cat,
                            onClick = {
                                if (form.category != cat) {
                                    form.category = cat
                                    val validForNewCategory = ServiceCatalog.subcategoriesFor(cat).toSet()
                                    form.selectedSubcategories = form.selectedSubcategories.filter { it in validForNewCategory }
                                }
                                onChanged()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_cat_${cat.name}")
                        )
                    }
                    repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubcategoryStep(
    form: PublishFormState,
    userCustomServices: List<String>,
    onOpenPicker: () -> Unit,
    onChangeCategory: () -> Unit,
    errorField: FormField?,
    onChanged: () -> Unit
) {
    val quickSubcategories = remember(form.category) { ServiceCatalog.subcategoriesFor(form.category).take(8) }
    val allCount = remember(form.category) { ServiceCatalog.subcategoriesFor(form.category).size }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryEmblem(category = form.category, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = form.category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = form.category.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AppTextButton(
                text = "Смени",
                onClick = onChangeCategory,
                contentDescription = "Смени категорията",
                modifier = Modifier.testTag("create_change_category_btn")
            )
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        StepSectionLabel(
            text = "Популярни в категорията",
            modifier = Modifier.weight(1f)
        )
        if (form.selectedSubcategories.isNotEmpty()) {
            AppTextButton(
                text = "Изчисти избора",
                onClick = {
                    form.selectedSubcategories = emptyList()
                    onChanged()
                },
                modifier = Modifier.testTag("create_clear_subcategories_btn")
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        quickSubcategories.forEach { sub ->
            val isPicked = form.selectedSubcategories.any { it.equals(sub, ignoreCase = true) }
            AppFilterChip(
                selected = isPicked,
                onClick = {
                    form.selectedSubcategories = if (isPicked) {
                        form.selectedSubcategories.filterNot { it.equals(sub, ignoreCase = true) }
                    } else {
                        (form.selectedSubcategories + sub).distinct().take(25)
                    }
                    onChanged()
                },
                label = sub,
                leadingIcon = if (isPicked) Icons.Rounded.Check else null
            )
        }
    }

    Surface(
        onClick = onOpenPicker,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_category_picker_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Търси сред всички подкатегории ($allCount)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = form.category.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (form.selectedSubcategories.isNotEmpty()) {
        AppCard(
            color = MaterialTheme.extended.offerContainer,
            border = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_selected_subcategories_box")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Избрани услуги (${form.selectedSubcategories.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.extended.onOfferContainer
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    form.selectedSubcategories.forEach { sub ->
                        AppFilterChip(
                            selected = true,
                            onClick = { form.selectedSubcategories = form.selectedSubcategories - sub },
                            label = sub,
                            trailingIcon = Icons.Rounded.Close,
                            modifier = Modifier.semantics { contentDescription = "Премахни $sub" }
                        )
                    }
                }
            }
        }
    }

    AnimatedVisibility(visible = form.category == ServiceCategory.OTHER) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = form.customCategory,
                onValueChange = {
                    if (it.length <= 60) form.customCategory = it
                    onChanged()
                },
                label = { Text("Ваша персонализирана категория") },
                isError = errorField == FormField.CUSTOM_CATEGORY,
                placeholder = { Text("Например: Монтаж на климатик или триизмерно принтиране") },
                singleLine = true,
                shape = RoundedCornerShape(Radius.sm),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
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
                        AppFilterChip(
                            selected = form.customCategory == preset,
                            onClick = { form.customCategory = preset },
                            label = preset
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: ServiceCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (isSelected) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.extended.cardBorder
        ),
        modifier = modifier.semantics { role = Role.RadioButton }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 60.dp)
                .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                CategoryEmblem(category = category, modifier = Modifier.size(40.dp))
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = category.shortName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DetailsStep(
    form: PublishFormState,
    errorField: FormField?,
    onChanged: () -> Unit
) {
    if (form.isCompany) {
        OutlinedTextField(
            value = form.companyName,
            onValueChange = {
                if (it.length <= 80) form.companyName = it
                onChanged()
            },
            label = { Text("Име на фирмата") },
            isError = errorField == FormField.COMPANY_NAME,
            placeholder = { Text("Например: Строй Ремонт БГ ЕООД") },
            leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            supportingText = { CounterText(form.companyName.length, 80, minimum = 2) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(Radius.sm),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_company_name_input")
        )
    }
    OutlinedTextField(
        value = form.title,
        onValueChange = {
            if (it.length <= 120) form.title = it
            onChanged()
        },
        label = {
            Text(
                when {
                    form.isRequest -> "Каква услуга търсите?"
                    form.isCompany -> "Заглавие на дейността / обявата"
                    else -> "Заглавие на услугата"
                }
            )
        },
        isError = errorField == FormField.TITLE,
        placeholder = {
            Text(
                when {
                    form.isRequest -> "Например: Търся майстор за плочки в баня"
                    form.isCompany -> "Например: Цялостни ремонти и строителство до ключ"
                    else -> "Например: Монтаж на гипсокартон и шпакловка"
                }
            )
        },
        supportingText = { CounterText(form.title.length, 120, minimum = 5) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_title_input")
    )
    OutlinedTextField(
        value = form.description,
        onValueChange = {
            if (it.length <= 2000) form.description = it
            onChanged()
        },
        label = {
            Text(
                when {
                    form.isRequest -> "Подробно описание на задачата"
                    form.isCompany -> "Описание на фирмата и услугите"
                    else -> "Подробно описание на услугата"
                }
            )
        },
        isError = errorField == FormField.DESCRIPTION,
        placeholder = {
            Text(
                when {
                    form.isRequest -> "Опишете обема на работата, адреса и важните изисквания…"
                    form.isCompany -> "Представете дейността на фирмата, опита, екипа и предлаганите услуги…"
                    else -> "Опишете какво включва услугата, материалите и начина на работа…"
                }
            )
        },
        supportingText = { CounterText(form.description.length, 2000, minimum = 10) },
        minLines = 5,
        maxLines = 10,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_desc_input")
    )
    InlineMessage(
        text = when {
            form.isRequest -> "Посочете район, срок и важните изисквания. Така ще получите по-точни оферти."
            form.isCompany -> "Добавете кратко представяне на фирмата, опит и гаранции за клиентите."
            else -> "Споменете опит, гаранция и какво е включено в цената."
        },
        tone = PillTone.Neutral,
        icon = Icons.Rounded.Info
    )
}

/** "12 / 120" helper; below [minimum] it also says how many characters are needed. */
@Composable
private fun CounterText(length: Int, max: Int, minimum: Int) {
    Row(modifier = Modifier.fillMaxWidth()) {
        if (length in 1 until minimum) {
            Text(text = "Поне $minimum символа", modifier = Modifier.weight(1f))
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
        Text(text = "$length / $max", textAlign = TextAlign.End)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationStep(
    form: PublishFormState,
    anchorPlace: String,
    onOpenCityPicker: () -> Unit,
    errorField: FormField?,
    onChanged: () -> Unit
) {
    // Suggestions centre on the listing's first place, else the profile place, and stay put
    // while the owner ticks chips.
    val anchor = remember { form.selectedCities.firstOrNull() ?: anchorPlace }

    StepSectionLabel(if (form.isRequest) "Къде е задачата" else "Райони на обслужване")
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = if (form.isNationwide) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            if (form.isNationwide) 2.dp else 1.dp,
            if (form.isNationwide) MaterialTheme.colorScheme.primary else MaterialTheme.extended.cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .toggleable(
                value = form.isNationwide,
                role = Role.Checkbox,
                onValueChange = { on ->
                    form.isNationwide = on
                    if (on) form.selectedCities = emptyList()
                    onChanged()
                }
            )
            .testTag("create_city_nationwide")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = NATIONWIDE_LABEL, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (form.isRequest) "Подходящи са изпълнители от цялата страна" else "Работите в цялата страна",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RadioMark(selected = form.isNationwide, accent = MaterialTheme.colorScheme.primary)
        }
    }

    Text(
        text = "Или изберете населени места",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    PlaceQuickPicks(
        selected = if (form.isNationwide) emptySet() else form.selectedCities.toSet(),
        anchor = anchor,
        onPick = { itemCity ->
            form.isNationwide = false
            form.selectedCities = if (itemCity in form.selectedCities) {
                form.selectedCities - itemCity
            } else {
                form.selectedCities + itemCity
            }
            onChanged()
        },
        leadingAreas = listOf(ServiceCatalog.REMOTE),
        tagPrefix = "create_city_",
        multiSelect = true,
        onMore = onOpenCityPicker
    )
    AppOutlinedButton(
        text = "Всички градове и райони",
        onClick = onOpenCityPicker,
        leadingIcon = Icons.Rounded.Search,
        height = ControlHeight.medium,
        modifier = Modifier.testTag("create_city_search_dialog_btn")
    )

    AnimatedVisibility(
        visible = form.isNationwide || form.selectedCities.isNotEmpty(),
        enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.STANDARD)),
        exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST))
    ) {
        AppCard(
            color = MaterialTheme.extended.offerContainer,
            border = null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_selected_cities_summary")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (form.isNationwide) {
                        "Избран обхват: $NATIONWIDE_LABEL"
                    } else {
                        "Избрани населени места: ${form.selectedCities.joinToString(", ")}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.extended.onOfferContainer
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val removable = if (form.isNationwide) listOf(NATIONWIDE_LABEL) else form.selectedCities
                    removable.forEach { chosen ->
                        AppFilterChip(
                            selected = true,
                            onClick = {
                                if (chosen == NATIONWIDE_LABEL) {
                                    form.isNationwide = false
                                } else {
                                    form.selectedCities = form.selectedCities - chosen
                                }
                            },
                            label = chosen,
                            trailingIcon = Icons.Rounded.Close,
                            modifier = Modifier
                                .semantics { contentDescription = "Премахни $chosen" }
                                .testTag("remove_city_$chosen")
                        )
                    }
                }
            }
        }
    }

    if (form.isCompany) {
        Spacer(modifier = Modifier.height(4.dp))
        StepSectionLabel("Адрес, сайт и работно време")
        OutlinedTextField(
            value = form.companyAddress,
            onValueChange = {
                if (it.length <= 160) form.companyAddress = it
                onChanged()
            },
            label = { Text("Адрес на фирмата (задължително)") },
            isError = errorField == FormField.COMPANY_ADDRESS,
            placeholder = { Text("Например: ул. Витоша 45, София") },
            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            supportingText = { CounterText(form.companyAddress.length, 160, minimum = 5) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(Radius.sm),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_company_address_input")
        )
        OutlinedTextField(
            value = form.companyWebsite,
            onValueChange = {
                if (it.length <= 200) form.companyWebsite = it
                onChanged()
            },
            label = { Text("Уебсайт (по желание)") },
            isError = errorField == FormField.COMPANY_WEBSITE,
            placeholder = { Text("Например: https://firma.bg") },
            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            singleLine = true,
            shape = RoundedCornerShape(Radius.sm),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_company_website_input")
        )
        OutlinedTextField(
            value = form.workingHours,
            onValueChange = {
                if (it.length <= 120) form.workingHours = it
                onChanged()
            },
            label = { Text("Работно време (по желание)") },
            placeholder = { Text("Например: Пон – Пет, 08:30 – 18:00") },
            leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(Radius.sm),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_company_hours_input")
        )
    }

    Spacer(modifier = Modifier.height(4.dp))
    StepSectionLabel("Телефон за връзка")
    OutlinedTextField(
        value = form.contactPhone,
        onValueChange = {
            if (it.length <= 30) form.contactPhone = it
            onChanged()
        },
        label = { Text("Телефонен номер за връзка (задължително)") },
        isError = errorField == FormField.PHONE,
        placeholder = { Text("Например: +359 888 123 456") },
        supportingText = {
            Text("Номерът ще бъде видим в тази обява, за да се свързват с вас директно.")
        },
        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        singleLine = true,
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_phone_input")
    )
}

@Composable
private fun PricingStep(
    form: PublishFormState,
    errorField: FormField?,
    onChanged: () -> Unit
) {
    if (form.isCompany) {
        NegotiablePriceToggleCard(
            enabled = form.priceNegotiable,
            onToggle = {
                form.priceNegotiable = it
                if (!it && form.basicPrice.isBlank()) form.basicPrice = "50"
                onChanged()
            }
        )
    }

    if (!(form.isCompany && form.priceNegotiable)) {
        StepSectionLabel("Начин на ценообразуване")
        PricingTypeSelector(
            selected = form.pricingType,
            onSelect = {
                form.pricingType = it
                onChanged()
            }
        )
    }

    AnimatedVisibility(
        visible = !form.usePackages,
        enter = fadeIn(tween(Motion.STANDARD)) + expandVertically(tween(Motion.STANDARD)),
        exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.STANDARD))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!(form.isCompany && form.priceNegotiable)) {
                OutlinedTextField(
                    value = form.basicPrice,
                    onValueChange = {
                        form.basicPrice = it.filter(Char::isDigit).take(6)
                        onChanged()
                    },
                    label = {
                        Text(
                            when {
                                form.isRequest && form.pricingType == PricingType.HOURLY -> "Бюджет в евро на час"
                                form.isRequest -> "Общ бюджет в евро"
                                form.pricingType == PricingType.HOURLY -> "Цена в евро на час"
                                else -> "Обща цена в евро"
                            }
                        )
                    },
                    suffix = { Text(if (form.pricingType == PricingType.HOURLY) "€ / час" else "€") },
                    isError = errorField == FormField.PRICE,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("basic_price_input")
                )
            }
            DaysField(
                value = form.basicDays,
                onValueChange = {
                    form.basicDays = it
                    onChanged()
                },
                label = if (form.isRequest) "Желан срок в дни по избор" else "Срок за изпълнение в дни по избор",
                tag = "basic_days_input",
                isError = errorField == FormField.DAYS
            )
            QuickDaysRow(
                current = form.basicDays,
                onPick = {
                    form.basicDays = it
                    onChanged()
                }
            )
            PriceSummaryCard(form)
        }
    }

    if (!form.isRequest && !(form.isCompany && form.priceNegotiable)) {
        PackagesToggleCard(
            enabled = form.packagesEnabled,
            onToggle = {
                form.setPackages(it)
                onChanged()
            }
        )
    }

    AnimatedVisibility(
        visible = form.usePackages,
        enter = fadeIn(tween(Motion.STANDARD)) + expandVertically(tween(Motion.STANDARD)),
        exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.STANDARD))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TierEditor(
                tierName = "Базов",
                tone = PillTone.Neutral,
                pricingType = form.pricingType,
                title = form.basicTitle,
                onTitleChange = { form.basicTitle = it },
                description = form.basicDesc,
                onDescriptionChange = { form.basicDesc = it },
                price = form.basicPrice,
                onPriceChange = {
                    form.basicPrice = it
                    onChanged()
                },
                days = form.basicDays,
                onDaysChange = {
                    form.basicDays = it
                    onChanged()
                },
                tagPrefix = "basic",
                priceError = errorField == FormField.PRICE,
                daysError = errorField == FormField.DAYS
            )
            TierEditor(
                tierName = "Стандартен",
                tone = PillTone.Primary,
                pricingType = form.pricingType,
                title = form.standardTitle,
                onTitleChange = { form.standardTitle = it },
                description = form.standardDesc,
                onDescriptionChange = { form.standardDesc = it },
                price = form.standardPrice,
                onPriceChange = {
                    form.standardPrice = it
                    onChanged()
                },
                days = form.standardDays,
                onDaysChange = {
                    form.standardDays = it
                    onChanged()
                },
                tagPrefix = "standard",
                priceError = errorField == FormField.STANDARD_PRICE,
                daysError = errorField == FormField.STANDARD_DAYS
            )
            TierEditor(
                tierName = "Премиум",
                tone = PillTone.Highlight,
                pricingType = form.pricingType,
                title = form.premiumTitle,
                onTitleChange = { form.premiumTitle = it },
                description = form.premiumDesc,
                onDescriptionChange = { form.premiumDesc = it },
                price = form.premiumPrice,
                onPriceChange = {
                    form.premiumPrice = it
                    onChanged()
                },
                days = form.premiumDays,
                onDaysChange = {
                    form.premiumDays = it
                    onChanged()
                },
                tagPrefix = "premium",
                priceError = errorField == FormField.PREMIUM_PRICE,
                daysError = errorField == FormField.PREMIUM_DAYS
            )
        }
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
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = if (selected) MaterialTheme.extended.offerContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.extended.cardBorder),
        modifier = modifier
            .semantics { role = Role.RadioButton }
            .testTag("pricing_type_${option.name}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (option == PricingType.HOURLY) Icons.Rounded.Schedule else Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                RadioMark(selected = selected, accent = accent)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = option.displayName, style = MaterialTheme.typography.titleSmall)
            Text(
                text = if (option == PricingType.HOURLY) "Плащане според отработените часове" else "Фиксирана сума за цялата работа",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DaysField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(label) },
        placeholder = { Text("Оставете празно за: По договорка") },
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        singleLine = true,
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Изчисти срока", modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = RoundedCornerShape(Radius.sm),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickDaysRow(current: String, onPick: (String) -> Unit) {
    val options = listOf("1", "3", "7", "14", "30")
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { days ->
            AppFilterChip(
                selected = current == days,
                onClick = { onPick(days) },
                label = formatDaysFull(days.toInt()),
                modifier = Modifier.testTag("days_quick_$days")
            )
        }
        AppFilterChip(
            selected = current.isBlank(),
            onClick = { onPick("") },
            label = "По договорка",
            modifier = Modifier.testTag("days_quick_none")
        )
    }
}

@Composable
private fun PriceSummaryCard(form: PublishFormState) {
    val negotiable = form.isCompany && form.priceNegotiable
    val price = if (negotiable) 0 else (form.basicPrice.trim().toIntOrNull() ?: 0)
    val days = form.basicDays.trim().toIntOrNull() ?: 0
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (negotiable) {
                InfoRow(
                    icon = Icons.Rounded.Payments,
                    label = "Обявена цена",
                    value = "По договаряне според обекта и офертата"
                )
            } else if (price > 0) {
                InfoRow(
                    icon = Icons.Rounded.Payments,
                    label = if (form.isRequest) "Обявен бюджет" else "Обявена цена",
                    value = "$price ${form.pricingType.unitLabel}"
                )
            }
            InfoRow(
                icon = if (days > 0) Icons.Rounded.Schedule else Icons.Rounded.Check,
                label = when {
                    days <= 0 -> "Срок"
                    form.isRequest -> "Желан срок за изпълнение"
                    else -> "Срок за изпълнение"
                },
                value = if (days > 0) formatDaysFull(days) else "По договорка без фиксиран срок",
                iconTint = if (days > 0) MaterialTheme.colorScheme.primary else MaterialTheme.extended.success,
                iconBackground = if (days > 0) MaterialTheme.extended.offerContainer else MaterialTheme.extended.successContainer
            )
        }
    }
}

@Composable
private fun NegotiablePriceToggleCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle)
            .testTag("create_price_negotiable_switch")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.extended.offerContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Цена по договаряне", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Подходящо за фирми с индивидуални оферти след оглед или запитване.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun PackagesToggleCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.md))
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle)
            .testTag("create_packages_toggle")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.extended.highlightContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Inventory,
                    contentDescription = null,
                    tint = MaterialTheme.extended.onHighlightContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Различни пакети", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Базов, Стандартен и Премиум с различна цена и обхват.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun TierEditor(
    tierName: String,
    tone: PillTone,
    pricingType: PricingType,
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    days: String,
    onDaysChange: (String) -> Unit,
    tagPrefix: String,
    priceError: Boolean = false,
    daysError: Boolean = false
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = tierName, tone = tone)
                Spacer(modifier = Modifier.weight(1f))
                val parsed = price.toIntOrNull() ?: 0
                if (parsed > 0) {
                    Text(
                        text = formatEuro(parsed) + if (pricingType == PricingType.HOURLY) "\u00A0/\u00A0час" else "",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) onTitleChange(it) },
                label = { Text("Име на пакета (по желание)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(Radius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 300) onDescriptionChange(it) },
                label = { Text("Какво включва") },
                supportingText = { Text("${description.length} / 300", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(Radius.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${tagPrefix}_desc_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = price,
                    onValueChange = { onPriceChange(it.filter(Char::isDigit).take(6)) },
                    label = { Text("Цена") },
                    isError = priceError,
                    suffix = { Text(if (pricingType == PricingType.HOURLY) "€/ч" else "€") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_price_input")
                )
                OutlinedTextField(
                    value = days,
                    onValueChange = { onDaysChange(it.filter(Char::isDigit).take(3)) },
                    label = { Text("Срок (дни)") },
                    isError = daysError,
                    placeholder = { Text("По договорка") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_days_input")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtrasStep(form: PublishFormState, isEditing: Boolean) {
    OutlinedTextField(
        value = form.tagsInput,
        onValueChange = { form.tagsInput = it },
        label = { Text("Ключови думи, разделени със запетая") },
        placeholder = {
            Text(
                if (form.isRequest) "Например: спешно, център, с фактура"
                else "Например: шпакловка, плочки, с гаранция"
            )
        },
        supportingText = { Text("До 10 ключови думи") },
        singleLine = true,
        shape = RoundedCornerShape(Radius.sm),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("create_tags_input")
    )
    val parsed = form.parsedTags()
    if (parsed.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            parsed.forEach { TagChip(text = it, tone = PillTone.Primary) }
        }
    }

    if (isEditing) {
        Spacer(modifier = Modifier.height(4.dp))
        StepSectionLabel("Статус на обявата")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ListingStatus.entries.forEach { statusOption ->
                AppFilterChip(
                    selected = form.listingStatus == statusOption,
                    onClick = { form.listingStatus = statusOption },
                    label = statusOption.displayName,
                    modifier = Modifier.testTag("create_status_${statusOption.name}")
                )
            }
        }
    }
}

@Composable
private fun ReviewStep(
    form: PublishFormState,
    isEditing: Boolean,
    ownerName: String,
    onEditStep: (PublishStep) -> Unit
) {
    val preview = form.previewListing(isEditing, ownerName)
    StepSectionLabel("Така ще изглежда обявата")
    Box(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "Преглед на обявата: ${preview.title}"
        }
    ) {
        ServiceListingCard(
            service = preview,
            isFavorite = false,
            isOwnListing = true,
            onClick = {},
            onToggleFavorite = {},
            showStatusBadge = isEditing
        )
        // The preview is a picture of the card, not a working one.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {}
        )
    }

    StepSectionLabel("Данни за обявата")
    val bPrice = if (form.isCompany && form.priceNegotiable) 0 else (form.basicPrice.toIntOrNull() ?: 0)
    val bDays = form.basicDays.trim().toIntOrNull() ?: 0
    val unit = if (form.pricingType == PricingType.HOURLY) "/\u00A0час" else "общо"
    fun daysText(days: Int) = if (days > 0) formatDaysFull(days) else "По договорка"
    val categoryText = form.category.displayName
    val servicesText = buildList {
        form.cleanCustomCategory().takeIf { it.isNotEmpty() }?.let(::add)
        addAll(form.cleanSubcategories())
    }.joinToString(", ")
    val citiesText = if (form.isNationwide) NATIONWIDE_LABEL else form.selectedCities.joinToString(", ")
    val tiers = form.usePackages && form.packagesDiffer()
    val priceText = when {
        form.isCompany && form.priceNegotiable -> "По договаряне"
        tiers -> "Базов ${formatEuro(bPrice)} · Стандартен ${formatEuro(form.standardPrice.toIntOrNull() ?: 0)} · " +
            "Премиум ${formatEuro(form.premiumPrice.toIntOrNull() ?: 0)} ($unit)"
        else -> "${formatEuro(bPrice)}\u00A0$unit"
    }
    val daysValue = if (tiers) {
        "${daysText(bDays)} · ${daysText(form.standardDays.trim().toIntOrNull() ?: 0)} · " +
            daysText(form.premiumDays.trim().toIntOrNull() ?: 0)
    } else {
        daysText(bDays)
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        ReviewRow("Тип", form.listingType.sectionTitle, PublishStep.TYPE, onEditStep)
        HairlineDivider()
        ReviewRow("Категория", categoryText, PublishStep.CATEGORY, onEditStep)
        HairlineDivider()
        ReviewRow(if (form.isRequest) "Задачи" else "Услуги", servicesText, PublishStep.SUBCATEGORY, onEditStep, maxLines = 4)
        if (form.isCompany) {
            HairlineDivider()
            ReviewRow("Фирма", form.cleanCompanyName(), PublishStep.DETAILS, onEditStep)
        }
        HairlineDivider()
        ReviewRow("Заглавие", form.cleanTitle(), PublishStep.DETAILS, onEditStep)
        HairlineDivider()
        ReviewRow("Описание", form.cleanDescription(), PublishStep.DETAILS, onEditStep, maxLines = 3)
        HairlineDivider()
        ReviewRow(
            "Снимки",
            if (form.galleryImages.isEmpty()) "Без снимки" else "${form.galleryImages.size} от 4",
            PublishStep.PHOTOS,
            onEditStep
        )
        HairlineDivider()
        ReviewRow("Локация", citiesText, PublishStep.LOCATION, onEditStep, maxLines = 3)
        if (form.isCompany) {
            HairlineDivider()
            ReviewRow("Адрес", form.cleanCompanyAddress(), PublishStep.LOCATION, onEditStep, maxLines = 3)
            HairlineDivider()
            ReviewRow(
                "Уебсайт",
                form.cleanCompanyWebsite().ifBlank { "Няма" },
                PublishStep.LOCATION,
                onEditStep
            )
            if (form.cleanWorkingHours().isNotBlank()) {
                HairlineDivider()
                ReviewRow("Работно време", form.cleanWorkingHours(), PublishStep.LOCATION, onEditStep)
            }
        }
        HairlineDivider()
        ReviewRow("Телефон", form.contactPhone.trim(), PublishStep.LOCATION, onEditStep)
        HairlineDivider()
        ReviewRow(if (form.isRequest) "Бюджет" else "Цена", priceText, PublishStep.PRICING, onEditStep, maxLines = 3)
        HairlineDivider()
        ReviewRow("Срок", daysValue, PublishStep.PRICING, onEditStep)
        HairlineDivider()
        ReviewRow(
            "Ключови думи",
            form.parsedTags().joinToString(", ").ifBlank { "Няма" },
            PublishStep.EXTRAS,
            onEditStep
        )
        if (isEditing) {
            HairlineDivider()
            ReviewRow("Статус", form.listingStatus.displayName, PublishStep.EXTRAS, onEditStep)
        }
    }
}

@Composable
private fun ReviewRow(
    label: String,
    value: String,
    step: PublishStep,
    onEditStep: (PublishStep) -> Unit,
    maxLines: Int = 2
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
        AppTextButton(
            text = "Промени",
            onClick = { onEditStep(step) },
            contentDescription = "Промени: $label",
            modifier = Modifier.testTag("review_edit_${step.name}_$label")
        )
    }
}

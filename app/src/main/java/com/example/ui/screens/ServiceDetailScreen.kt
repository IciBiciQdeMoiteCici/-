package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.directory.marketplaceProvenance
import com.example.data.schedule.ProviderAvailabilitySettings
import com.example.data.schedule.ScheduleValidator
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.Review
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.formatDaysFull
import com.example.data.remote.normalizeWebsiteUrl
import com.example.data.remote.resolvedCities
import com.example.data.remote.resolvedListingStatus
import com.example.data.remote.resolvedPricingType
import com.example.data.remote.resolvedSubcategories
import com.example.ui.components.ListingStatusSelector
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.Base64Photo
import com.example.ui.components.ButtonWidths
import com.example.ui.components.ButtonTone
import com.example.ui.components.CategoryEmblem
import com.example.ui.components.ClosedBar
import com.example.ui.components.EmptyState
import com.example.ui.components.FavoriteToggle
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HeroSkeletonCard
import com.example.ui.components.HiddenListingBadge
import com.example.ui.components.HiddenListingNotice
import com.example.ui.components.IconCircleButton
import com.example.ui.components.InfoRow
import com.example.ui.components.InlineMessage
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.ListingStatusBadge
import com.example.ui.components.ListingTypePill
import com.example.ui.components.PersonSafety
import com.example.ui.components.PhotoGalleryHeader
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.PillTone
import com.example.ui.components.ProvenanceCard
import com.example.ui.components.formatListingDate
import com.example.ui.components.PriceLabel
import com.example.ui.components.RatingInline
import com.example.ui.components.RatingStars
import com.example.ui.components.ReportReviewButton
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.ServicePackage
import com.example.ui.components.StatusPill
import com.example.ui.components.TagChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.displayAuthorName
import com.example.ui.components.flushStart
import com.example.ui.components.formatEuro
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.hasDistinctPackages
import com.example.ui.components.isCompanyListing
import com.example.ui.components.isRequestListing
import com.example.ui.components.openLink
import com.example.ui.components.packages
import com.example.ui.components.priceUnitShort
import com.example.ui.components.rememberButtonWidths
import com.example.ui.theme.IconSize
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceDetailScreen(
    currentUserId: String,
    service: ServiceListing?,
    ownerPublicProfile: UserProfile?,
    ownerRating: UserRatingSummary?,
    reviews: List<Review>,
    isFavorite: Boolean,
    isSavingOrder: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditService: (String) -> Unit,
    onUpdateServiceStatus: (String, ListingStatus) -> Unit = { _, _ -> },
    onDeleteService: (String) -> Unit,
    onOpenOwnerProfile: (String) -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onPlaceOrder: (service: ServiceListing, tierName: String, priceBgn: Int, days: Int, requirements: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** True when the server has answered and there is no such listing, or it is hidden. */
    isMissing: Boolean = false,
    /** Reporting this listing and unblocking its author. Null for the person's own listing. */
    safety: PersonSafety? = null,
    onReportReview: ((Review) -> Unit)? = null,
    isSponsored: Boolean = false,
    availability: ProviderAvailabilitySettings? = null,
    onBookSlot: (() -> Unit)? = null,
    onContactClicked: ((String) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    if (service == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AppTopBar(title = "Обява", onBack = onBack, backTag = "detail_back_btn")
            if (isMissing) {
                EmptyState(
                    title = "Обявата не се отвори",
                    subtitle = "Може да е изтрита или скрита. Ако нямате интернет връзка, опитайте отново по-късно.",
                    art = { SceneIllustration(SceneArt.Error, it) },
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .testTag("detail_missing")
                )
                return@Column
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroSkeletonCard()
                ListingCardSkeleton()
            }
        }
        return
    }

    val context = LocalContext.current
    var showOrderDialog by remember { mutableStateOf(false) }
    var orderRequirements by remember { mutableStateOf("") }
    var orderError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var galleryViewerIndex by remember { mutableStateOf<Int?>(null) }
    var portfolioViewerIndex by remember { mutableStateOf<Int?>(null) }
    var selectedTier by rememberSaveable(service.id) { mutableIntStateOf(0) }

    val isRequest = service.isRequestListing()
    val isCompany = service.isCompanyListing()
    val isOwner = service.ownerId == currentUserId
    val category = ServiceCategory.fromKey(service.category)
    val subcategories = service.resolvedSubcategories().filter { it != category.displayName }
    val currentStatus = service.resolvedListingStatus()
    val packages = remember(service) { service.packages() }
    val showPackages = remember(service) { service.hasDistinctPackages() }
    val chosen = if (showPackages) packages[selectedTier.coerceIn(0, packages.lastIndex)] else packages.first()
    val contactPhone = service.ownerPhone.takeIf { it.isNotBlank() }
        ?: ownerPublicProfile?.phone?.takeIf { it.isNotBlank() }
        ?: ""
    val portfolio = ownerPublicProfile?.portfolioImages.orEmpty().filter { it.isNotBlank() }
    val photos = service.galleryImages.filter { it.isNotBlank() }

    val listState = rememberLazyListState()
    val collapseThreshold = with(LocalDensity.current) { 200.dp.toPx() }
    val headerCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > collapseThreshold
        }
    }

    val allowPhone = availability?.phoneContactEnabled != false
    val allowChat = availability?.chatContactEnabled != false
    val allowBooking = !isOwner && ScheduleValidator.isBookingActionVisible(availability) && onBookSlot != null

    val callOwner: () -> Unit = {
        onContactClicked?.invoke("phone")
        if (contactPhone.isBlank()) {
            onShowMessage("Авторът на обявата не е посочил телефонен номер.")
        } else if (!dialPhoneNumber(context, contactPhone)) {
            onShowMessage("Неуспешно отваряне на телефонния указател.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("detail_list"),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                item(key = "gallery") {
                    val coverHint = "${service.title} ${service.companyName} ${service.customCategory} ${subcategories.joinToString(" ")}"
                    PhotoGalleryHeader(
                        images = photos,
                        category = category,
                        onOpen = { galleryViewerIndex = it },
                        seedKey = service.id,
                        textHint = coverHint,
                        isBusiness = isCompany,
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .fillMaxWidth()
                            .height(292.dp)
                            .clip(RoundedCornerShape(bottomStart = Radius.lg, bottomEnd = Radius.lg))
                    )
                }

                item(key = "summary") {
                    SummaryBlock(
                        service = service,
                        category = category,
                        currentStatus = currentStatus,
                        showStatus = isOwner || currentStatus != ListingStatus.ACTIVE,
                        isSponsored = isSponsored,
                        reviews = reviews,
                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp)
                    )
                }

                item(key = "price") {
                    PriceCard(
                        service = service,
                        isRequest = isRequest,
                        packages = packages,
                        showPackages = showPackages,
                        selectedTier = selectedTier,
                        onSelectTier = { selectedTier = it },
                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp)
                    )
                }

                if (showPackages) {
                    item(key = "compare") {
                        PackageComparison(
                            packages = packages,
                            pricingNote = if (service.resolvedPricingType() == PricingType.HOURLY) {
                                "Цените в пакетите са на час."
                            } else {
                                "Цените в пакетите са общо за услугата."
                            },
                            selectedTier = selectedTier,
                            onSelectTier = { selectedTier = it },
                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 16.dp)
                        )
                    }
                }

                if (service.hiddenByModerator) {
                    item(key = "hidden") {
                        HiddenListingNotice(
                            reason = service.hiddenReason,
                            isOwner = isOwner,
                            modifier = Modifier
                                .padding(start = Space.screen, end = Space.screen, top = 16.dp)
                                .testTag("detail_hidden")
                        )
                    }
                } else if (isOwner) {
                    item(key = "owner_status") {
                        AppCard(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 16.dp)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Управление на статуса",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ListingStatusSelector(
                                    current = currentStatus,
                                    onSelect = { statusOption -> onUpdateServiceStatus(service.id, statusOption) },
                                    tagPrefix = "detail_status_"
                                )
                            }
                        }
                    }
                }

                if (isCompany && (service.companyName.isNotBlank() || service.companyAddress.isNotBlank() || service.companyWebsite.isNotBlank() || service.workingHours.isNotBlank())) {
                    item(key = "company_info") {
                        CompanyDetailsCard(
                            service = service,
                            onOpenWebsite = { raw ->
                                val url = normalizeWebsiteUrl(raw)
                                if (url.isNotBlank() && !openLink(context, url)) {
                                    onShowMessage("Няма приложение, което да отвори сайта.")
                                }
                            },
                            onOpenMap = { address ->
                                val query = Uri.encode(listOf(service.companyName, address, service.resolvedCities().firstOrNull()).filter { !it.isNullOrBlank() }.joinToString(", "))
                                if (!openLink(context, "geo:0,0?q=$query")) {
                                    onShowMessage("Няма инсталирано приложение за карти.")
                                }
                            },
                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 20.dp)
                        )
                    }
                }

                item(key = "author") {
                    Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 28.dp)) {
                        SectionHeader(
                            title = when {
                                isRequest -> "Публикувано от"
                                isCompany -> "Представител / контакт"
                                else -> "Изпълнител"
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AuthorCard(
                            service = service,
                            ownerPublicProfile = ownerPublicProfile,
                            ownerRating = ownerRating,
                            contactPhone = if (allowPhone) contactPhone else "",
                            allowBooking = allowBooking,
                            onBookSlot = onBookSlot,
                            onOpenProfile = { onOpenOwnerProfile(service.ownerId) },
                            onCall = callOwner
                        )
                    }
                }

                item(key = "description") {
                    Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 28.dp)) {
                        SectionHeader(
                            title = when {
                                isRequest -> "Описание на задачата"
                                isCompany -> "За фирмата и услугите"
                                else -> "Описание на услугата"
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExpandableText(text = service.description)
                        val tags = service.tags.filter { it.isNotBlank() }
                        if (tags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tags.forEach { tag -> TagChip(text = tag) }
                            }
                        }
                    }
                }

                if (subcategories.isNotEmpty()) {
                    item(key = "subcategories") {
                        Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 28.dp)) {
                            SectionHeader(title = if (isRequest) "Търсени услуги" else "Видове услуги")
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                subcategories.forEach { sub ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isRequest) MaterialTheme.colorScheme.secondary else MaterialTheme.extended.success,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(text = sub, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isRequest && portfolio.isNotEmpty()) {
                    item(key = "portfolio") {
                        Column(modifier = Modifier.padding(top = 28.dp)) {
                            SectionHeader(
                                title = "Портфолио",
                                subtitle = ownerPublicProfile?.portfolioDescription?.takeIf { it.isNotBlank() },
                                actionLabel = "Профил",
                                onAction = { onOpenOwnerProfile(service.ownerId) },
                                modifier = Modifier.padding(horizontal = Space.screen)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = Space.screen),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                itemsIndexed(portfolio) { index, encoded ->
                                    Base64Photo(
                                        encoded = encoded,
                                        contentDescription = "Снимка от портфолиото ${index + 1}",
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(RoundedCornerShape(Radius.sm))
                                            .clickable(onClickLabel = "Отвори снимката") { portfolioViewerIndex = index }
                                            .testTag("detail_portfolio_$index")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "provenance") {
                    val created = service.createdAt?.toDate()
                    val updated = service.updatedAt?.toDate()
                    val dateLine = listOfNotNull(
                        created?.let { "Публикувана на ${formatListingDate(it)}" },
                        updated?.takeIf { created == null || it.time - created.time > 86_400_000L }
                            ?.let { "обновена на ${formatListingDate(it)}" }
                    ).joinToString(" · ").ifBlank { null }
                    ProvenanceCard(
                        provenance = marketplaceProvenance(),
                        dateLine = dateLine,
                        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 28.dp)
                    )
                }

                if (!isOwner && safety != null) {
                    item(key = "report") {
                        AppTextButton(
                            text = "Подай сигнал",
                            contentDescription = "Подай сигнал за обявата",
                            onClick = safety.onReport,
                            leadingIcon = Icons.Rounded.OutlinedFlag,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = Space.screen, end = Space.screen, top = 8.dp)
                                .flushStart()
                                .testTag("detail_report")
                        )
                    }
                }

                item(key = "reviews_header") {
                    Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 28.dp)) {
                        SectionHeader(title = if (reviews.isEmpty()) "Отзиви" else "Отзиви (${reviews.size})")
                        Spacer(modifier = Modifier.height(10.dp))
                        if (reviews.isEmpty()) {
                            AppCard {
                                EmptyState(
                                    title = "Все още няма отзиви",
                                    subtitle = "Все още няма оценки за тази обява.",
                                    art = { SceneIllustration(SceneArt.Reviews, it) }
                                )
                            }
                        } else {
                            ReviewsOverview(reviews = reviews)
                        }
                    }
                }

                if (reviews.isNotEmpty()) {
                    itemsIndexed(reviews, key = { _, review -> "review_${review.id}" }) { _, review ->
                        ReviewItem(
                            review = review,
                            onReport = onReportReview
                                ?.takeIf { review.authorId != currentUserId && review.comment.isNotBlank() }
                                ?.let { report -> { report(review) } },
                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 12.dp)
                        )
                    }
                }
            }

            DetailTopBar(
                collapsed = headerCollapsed,
                title = service.title,
                isFavorite = isFavorite,
                onBack = onBack,
                onToggleFavorite = { onToggleFavorite(service.id) }
            )
        }

        if (safety?.isBlocked == true) {
            ClosedBar(
                text = "Блокирахте този човек.",
                actionText = "Отблокирай",
                actionTag = "detail_unblock",
                onAction = safety.onUnblock
            )
        } else if (service.hiddenByModerator && !isOwner) {
            ClosedBar(text = "Докато обявата е скрита, никой не може да поръчва.")
        } else DetailActionBar(
            isOwner = isOwner,
            canEdit = !service.hiddenByModerator,
            isRequest = isRequest,
            isSavingOrder = isSavingOrder,
            allowPhone = allowPhone,
            allowChat = allowChat,
            onDelete = { showDeleteConfirm = true },
            onEdit = { onEditService(service.id) },
            onCall = callOwner,
            onChat = {
                onContactClicked?.invoke("chat")
                onOpenChat(service.ownerId, service.ownerName, service.title)
            },
            onOrder = {
                orderError = null
                showOrderDialog = true
            }
        )
    }

    if (showOrderDialog) {
        OrderDialog(
            service = service,
            isRequest = isRequest,
            packages = packages,
            showPackages = showPackages,
            selectedTier = selectedTier,
            onSelectTier = { selectedTier = it },
            requirements = orderRequirements,
            onRequirementsChange = {
                if (it.length <= 1000) orderRequirements = it
                orderError = null
            },
            error = orderError,
            onDismiss = { showOrderDialog = false },
            onConfirm = {
                val clean = orderRequirements.trim()
                if (clean.length < 2) {
                    orderError = "Въведете поне 2 символа."
                } else {
                    showOrderDialog = false
                    // Package names must be one of the values the order rules accept.
                    val tierName = when {
                        isRequest -> "Оферта"
                        showPackages -> chosen.tierName
                        else -> "Базов"
                    }
                    onPlaceOrder(service, tierName, chosen.priceEur, chosen.days, clean)
                    orderRequirements = ""
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Изтриване на обява") },
            text = { Text("Сигурни ли сте, че искате да изтриете тази обява завинаги?") },
            confirmButton = {
                AppButton(
                    text = "Изтрий",
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteService(service.id)
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("confirm_delete_btn")
                )
            },
            dismissButton = {
                AppTextButton(text = "Отказ", onClick = { showDeleteConfirm = false })
            }
        )
    }

    galleryViewerIndex?.let { index ->
        PhotoViewerDialog(images = photos, startIndex = index, onDismiss = { galleryViewerIndex = null })
    }
    portfolioViewerIndex?.let { index ->
        PhotoViewerDialog(images = portfolio, startIndex = index, onDismiss = { portfolioViewerIndex = null })
    }
}

/** Transparent over the photo; turns into a solid bar with the title once the photo scrolls away. */
@Composable
private fun DetailTopBar(
    collapsed: Boolean,
    title: String,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val background by animateColorAsState(
        targetValue = if (collapsed) MaterialTheme.colorScheme.background else Color.Transparent,
        animationSpec = tween(Motion.FAST),
        label = "detail_bar_bg"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(64.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Назад",
                onClick = onBack,
                containerColor = if (collapsed) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLowest,
                bordered = false,
                elevated = !collapsed,
                modifier = Modifier.testTag("detail_back_btn")
            )
            Box(modifier = Modifier.weight(1f)) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = collapsed,
                    enter = fadeIn(tween(Motion.FAST)),
                    exit = fadeOut(tween(Motion.INSTANT))
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
            FavoriteToggle(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite,
                onImage = !collapsed,
                tag = "detail_favorite_btn"
            )
        }
        if (collapsed) HairlineDivider()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryBlock(
    service: ServiceListing,
    category: ServiceCategory,
    currentStatus: ListingStatus,
    showStatus: Boolean,
    isSponsored: Boolean,
    reviews: List<Review>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ListingTypePill(listingType = ListingType.fromKey(service.listingType))
            if (isSponsored && !service.hiddenByModerator) {
                StatusPill(
                    text = "Спонсорирано",
                    tone = PillTone.Highlight,
                    icon = Icons.Rounded.Campaign,
                    compact = true
                )
            }
            if (service.hiddenByModerator) {
                HiddenListingBadge()
            } else if (showStatus) {
                ListingStatusBadge(status = currentStatus)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryEmblem(
                category = category,
                modifier = Modifier.size(28.dp),
                seedKey = service.id,
                textHint = "${service.title} ${service.companyName} ${service.customCategory} ${service.resolvedSubcategories().joinToString(" ")}",
                isBusiness = service.isCompanyListing()
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = service.customCategory.takeIf { it.isNotBlank() }?.let { "${category.displayName} · $it" }
                    ?: category.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = service.title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (reviews.isNotEmpty()) {
            RatingInline(average = reviews.map { it.rating }.average(), count = reviews.size)
        } else {
            Text(
                text = "Все още без отзиви",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            val cities = service.resolvedCities().joinToString(", ").ifBlank { service.ownerCity }
            val posted = service.createdAt?.toDate()?.let { " · ${formatRelativeTime(it)}" }.orEmpty()
            Text(
                text = cities + posted,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PriceCard(
    service: ServiceListing,
    isRequest: Boolean,
    packages: List<ServicePackage>,
    showPackages: Boolean,
    selectedTier: Int,
    onSelectTier: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val chosen = if (showPackages) packages[selectedTier.coerceIn(0, packages.lastIndex)] else packages.first()
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (showPackages) {
                PackageTabs(
                    packages = packages,
                    selected = selectedTier,
                    onSelect = onSelectTier
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            AnimatedContent(
                targetState = chosen,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(Motion.INSTANT)) togetherWith fadeOut(tween(Motion.INSTANT))
                    } else {
                        (fadeIn(tween(Motion.STANDARD)) + slideInVertically(tween(Motion.STANDARD, easing = Motion.EmphasizedDecelerate)) { it / 6 }) togetherWith
                            (fadeOut(tween(Motion.FAST)) + slideOutVertically(tween(Motion.FAST)) { -it / 8 })
                    }
                },
                label = "package_details"
            ) { pkg ->
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRequest) "Ориентировъчен бюджет" else "Цена",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (pkg.priceEur > 0) {
                                PriceLabel(amountEur = pkg.priceEur, unit = service.priceUnitShort(), large = true)
                            } else {
                                Text("По договаряне", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isRequest) "Желан срок" else "Срок",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (pkg.days <= 0) "По договорка" else formatDaysFull(pkg.days),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    if (showPackages && (pkg.title.isNotBlank() || pkg.description.isNotBlank())) {
                        Spacer(modifier = Modifier.height(14.dp))
                        if (pkg.title.isNotBlank()) {
                            Text(text = pkg.title, style = MaterialTheme.typography.titleSmall)
                        }
                        if (pkg.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = pkg.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            // The deadline already sits beside the price above, so only the payment model follows.
            HairlineDivider(modifier = Modifier.padding(vertical = 14.dp))
            InfoRow(
                icon = Icons.Rounded.Payments,
                label = "Начин на плащане",
                value = service.resolvedPricingType().displayName
            )
        }
    }
}

/** Basic / Standard / Premium switcher. Each option is a tab for TalkBack. */
@Composable
private fun PackageTabs(
    packages: List<ServicePackage>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.sm))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        packages.forEachIndexed { index, pkg ->
            val isSelected = index == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                animationSpec = tween(Motion.FAST),
                label = "tier_bg_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ControlHeight.medium)
                    .clip(RoundedCornerShape(Radius.xs))
                    .background(bg)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .testTag("detail_package_$index"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = pkg.tierName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Side-by-side table of the three packages; tapping a column selects that package. */
@Composable
private fun PackageComparison(
    packages: List<ServicePackage>,
    pricingNote: String,
    selectedTier: Int,
    onSelectTier: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 14.dp)) {
            Text(
                text = "Сравнение на пакетите",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .padding(top = 40.dp, start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ComparisonLabel("Цена")
                    ComparisonLabel("Срок")
                }
                packages.forEachIndexed { index, pkg ->
                    val isSelected = index == selectedTier
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(Radius.sm))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable(onClickLabel = "Избери пакет ${pkg.tierName}") { onSelectTier(index) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = pkg.tierName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(20.dp)
                        )
                        Text(
                            text = if (pkg.priceEur > 0) formatEuro(pkg.priceEur) else "—",
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (pkg.days <= 0) "—" else formatDaysFull(pkg.days),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = pricingNote,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )
        }
    }
}

@Composable
private fun ComparisonLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.height(20.dp)
    )
}

@Composable
private fun CompanyDetailsCard(
    service: ServiceListing,
    onOpenWebsite: (String) -> Unit,
    onOpenMap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth().testTag("detail_company_card")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Данни за фирмата",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (service.companyName.isNotBlank()) {
                InfoRow(
                    icon = Icons.Rounded.Storefront,
                    label = "Фирма",
                    value = service.companyName
                )
            }
            if (service.companyAddress.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(onClickLabel = "Отвори на картата") { onOpenMap(service.companyAddress) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        InfoRow(
                            icon = Icons.Rounded.LocationOn,
                            label = "Адрес",
                            value = service.companyAddress
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (service.companyWebsite.isNotBlank()) {
                val url = normalizeWebsiteUrl(service.companyWebsite)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(onClickLabel = "Отвори уебсайта") { onOpenWebsite(url) }
                        .padding(vertical = 4.dp)
                        .testTag("detail_company_website"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        InfoRow(
                            icon = Icons.Rounded.Language,
                            label = "Уебсайт",
                            value = url.removePrefix("https://").removePrefix("http://").trimEnd('/')
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (service.workingHours.isNotBlank()) {
                InfoRow(
                    icon = Icons.Rounded.Schedule,
                    label = "Работно време",
                    value = service.workingHours
                )
            }
        }
    }
}

@Composable
private fun AuthorCard(
    service: ServiceListing,
    ownerPublicProfile: UserProfile?,
    ownerRating: UserRatingSummary?,
    contactPhone: String,
    allowBooking: Boolean,
    onBookSlot: (() -> Unit)?,
    onOpenProfile: () -> Unit,
    onCall: () -> Unit
) {
    val authorDisplay = service.displayAuthorName()
    AppCard(
        onClick = onOpenProfile,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_author_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = authorDisplay,
                size = 52.dp,
                photoUrl = ownerPublicProfile?.photoUrl?.takeIf { it.isNotBlank() }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = authorDisplay,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val headline = service.ownerTitle.ifBlank { ownerPublicProfile?.headline.orEmpty() }
                if (headline.isNotBlank()) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                RatingInline(
                    average = ownerRating?.averageRating ?: 0.0,
                    count = ownerRating?.reviewCount ?: 0
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Профил",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Преглед на профила",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (contactPhone.isNotBlank()) {
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Обади се", onClick = onCall)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Phone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = contactPhone,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
                // The whole row dials; this pill only shows it, in the shape of a button.
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = ControlHeight.small)
                            .padding(start = 12.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(IconSize.sm))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Обади се", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (allowBooking && onBookSlot != null) {
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = "Запази час", onClick = onBookSlot)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("detail_book_slot_btn"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Календар за заетост",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(Radius.pill),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = ControlHeight.small)
                            .padding(start = 12.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Запази час", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** Description that folds after six lines, with an explicit "show more" control. */
@Composable
private fun ExpandableText(text: String, collapsedLines: Int = 6) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var overflows by remember { mutableStateOf(false) }
    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result -> if (!expanded) overflows = result.hasVisualOverflow }
        )
        if (overflows || expanded) {
            AppTextButton(
                text = if (expanded) "Покажи по-малко" else "Покажи още",
                onClick = { expanded = !expanded },
                trailingIcon = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                // Lines the label up with the text above instead of the pill's inner padding.
                modifier = Modifier
                    .offset(x = (-12).dp)
                    .testTag("detail_description_toggle")
            )
        }
    }
}

@Composable
private fun ReviewsOverview(reviews: List<Review>) {
    val average = reviews.map { it.rating }.average()
    val counts = (5 downTo 1).map { star -> star to reviews.count { it.rating.coerceIn(1, 5) == star } }
    AppCard {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%.1f", average),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold)
                )
                RatingStars(rating = average, starSize = 16.dp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (reviews.size == 1) "1 отзив" else "${reviews.size} отзива",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                counts.forEach { (star, count) ->
                    val fraction = if (reviews.isEmpty()) 0f else count.toFloat() / reviews.size
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$star",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(14.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(Radius.pill))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction)
                                    .background(MaterialTheme.extended.star, RoundedCornerShape(Radius.pill))
                            )
                        }
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewItem(review: Review, modifier: Modifier = Modifier, onReport: (() -> Unit)? = null) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(name = review.authorName, size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = review.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val date = review.createdAt?.toDate()
                    if (date != null) {
                        Text(
                            text = formatRelativeTime(date),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                RatingStars(rating = review.rating.coerceIn(1, 5).toDouble(), starSize = 14.dp)
                if (onReport != null) ReportReviewButton(author = review.authorName, onClick = onReport)
            }
            if (review.comment.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = review.comment, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/* Bottom action row. [visitorActions] and [ownerActions] measure against these same numbers. */
private val ActionRowMaxWidth = 720.dp
private val ActionRowPadding = 16.dp
private val ActionRowGap = 10.dp
private val ActionCircleSize = 52.dp

/** Preferred share of a button pair's width for the left, quieter button; the main action gets the rest. */
private const val ChatShare = 1f / 2.2f
private const val DeleteShare = 1f / 2.35f
private const val SendingLabel = "Изпращане…"

/**
 * Width of the left button of a pair: its [preferredShare] of [shared], moved only as far as both
 * labels need to stay whole. Null when the two labels cannot fit side by side at all.
 */
private fun leftButtonWidth(shared: Dp, preferredShare: Float, leftNeeds: Dp, rightNeeds: Dp): Dp? =
    if (leftNeeds + rightNeeds > shared) null
    else (shared * preferredShare).coerceIn(leftNeeds, shared - rightNeeds)

/** The visitor's row. A null [chatLabel] means a round chat button. */
private data class VisitorActions(
    val chatLabel: String?,
    val chatWidth: Dp,
    val orderLabel: String,
    val orderWidth: Dp,
    val icons: Boolean
)

/**
 * Picks the clearest labels that fit whole at this width and font size: the full order label
 * before the short one, button icons only where they fit beside the words, and a round chat
 * button only when two worded buttons cannot share the row.
 */
private fun visitorActions(widths: ButtonWidths, rowWidth: Dp, isRequest: Boolean): VisitorActions {
    val chat = "Съобщение"
    val orderLabels = if (isRequest) listOf("Изпрати оферта", "Оферта") else listOf("Изпрати запитване", "Запитване")
    val shared = rowWidth - ActionCircleSize - ActionRowGap * 2
    for (order in orderLabels) {
        for (icons in listOf(true, false)) {
            val chatWidth = leftButtonWidth(
                shared = shared,
                preferredShare = ChatShare,
                leftNeeds = widths.forLabel(chat, withIcon = icons, outlined = true),
                rightNeeds = widths.forLabel(order, withIcon = icons)
            ) ?: continue
            return VisitorActions(chat, chatWidth, order, shared - chatWidth, icons)
        }
    }
    val soloWidth = rowWidth - ActionCircleSize * 2 - ActionRowGap * 2
    for (order in orderLabels) {
        for (icons in listOf(true, false)) {
            if (widths.forLabel(order, withIcon = icons) <= soloWidth) {
                return VisitorActions(null, ActionCircleSize, order, soloWidth, icons)
            }
        }
    }
    return VisitorActions(null, ActionCircleSize, orderLabels.last(), soloWidth, icons = false)
}

/** The owner's row. A null [deleteWidth] means a round delete button. */
private data class OwnerActions(val deleteWidth: Dp?, val icons: Boolean)

/** Both worded buttons with icons where they fit, else without; on the tightest rows a round delete button. */
private fun ownerActions(widths: ButtonWidths, rowWidth: Dp): OwnerActions {
    val shared = rowWidth - ActionRowGap
    for (icons in listOf(true, false)) {
        val deleteWidth = leftButtonWidth(
            shared = shared,
            preferredShare = DeleteShare,
            leftNeeds = widths.forLabel("Изтрий", withIcon = icons, outlined = true),
            rightNeeds = widths.forLabel("Редактирай", withIcon = icons)
        ) ?: continue
        return OwnerActions(deleteWidth, icons)
    }
    val editWidth = rowWidth - ActionCircleSize - ActionRowGap
    return OwnerActions(deleteWidth = null, icons = widths.forLabel("Редактирай", withIcon = true) <= editWidth)
}

@Composable
private fun DetailActionBar(
    isOwner: Boolean,
    /** False while a moderator keeps the listing hidden: then its owner can only delete it. */
    canEdit: Boolean,
    isRequest: Boolean,
    isSavingOrder: Boolean,
    allowPhone: Boolean = true,
    allowChat: Boolean = true,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onCall: () -> Unit,
    onChat: () -> Unit,
    onOrder: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            HairlineDivider()
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                val widths = rememberButtonWidths()
                val rowWidth = minOf(maxWidth, ActionRowMaxWidth) - ActionRowPadding * 2
                Row(
                    modifier = Modifier
                        .widthIn(max = ActionRowMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = ActionRowPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(ActionRowGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isOwner && !canEdit) {
                        AppOutlinedButton(
                            text = "Изтрий обявата",
                            onClick = onDelete,
                            leadingIcon = Icons.Rounded.DeleteOutline,
                            contentColor = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_delete_btn")
                        )
                    } else if (isOwner) {
                        val owner = remember(widths, rowWidth) { ownerActions(widths, rowWidth) }
                        val deleteWidth = owner.deleteWidth
                        if (deleteWidth == null) {
                            IconCircleButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Изтрий",
                                onClick = onDelete,
                                contentColor = MaterialTheme.colorScheme.error,
                                size = ActionCircleSize,
                                modifier = Modifier.testTag("detail_delete_btn")
                            )
                        } else {
                            AppOutlinedButton(
                                text = "Изтрий",
                                onClick = onDelete,
                                leadingIcon = if (owner.icons) Icons.Rounded.DeleteOutline else null,
                                contentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .width(deleteWidth)
                                    .testTag("detail_delete_btn")
                            )
                        }
                        AppButton(
                            text = "Редактирай",
                            onClick = onEdit,
                            leadingIcon = if (owner.icons) Icons.Rounded.Edit else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_edit_btn")
                        )
                    } else {
                        val visitor = remember(widths, rowWidth, isRequest) { visitorActions(widths, rowWidth, isRequest) }
                        // Where "Изпращане…" will not fit beside the spinner, the spinner shows alone.
                        val sendingLabelShown = remember(widths, visitor) {
                            widths.forLoadingLabel(SendingLabel) <= visitor.orderWidth
                        }
                        if (allowPhone) {
                            IconCircleButton(
                                icon = Icons.Rounded.Call,
                                contentDescription = "Обади се",
                                onClick = onCall,
                                size = ActionCircleSize,
                                modifier = Modifier.testTag("detail_call_btn")
                            )
                        }
                        if (allowChat) {
                            val chatLabel = visitor.chatLabel
                            if (chatLabel == null) {
                                IconCircleButton(
                                    icon = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = "Съобщение",
                                    onClick = onChat,
                                    size = ActionCircleSize,
                                    enabled = !isSavingOrder,
                                    modifier = Modifier.testTag("detail_chat_btn")
                                )
                            } else {
                                AppOutlinedButton(
                                    text = chatLabel,
                                    onClick = onChat,
                                    enabled = !isSavingOrder,
                                    leadingIcon = if (visitor.icons) Icons.AutoMirrored.Rounded.Chat else null,
                                    modifier = Modifier
                                        .width(visitor.chatWidth)
                                        .testTag("detail_chat_btn")
                                )
                            }
                        }
                        AppButton(
                            text = visitor.orderLabel,
                            onClick = onOrder,
                            loading = isSavingOrder,
                            loadingText = SendingLabel,
                            loadingLabelShown = sendingLabelShown,
                            enabled = !isSavingOrder,
                            leadingIcon = if (visitor.icons) Icons.AutoMirrored.Rounded.Send else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_order_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderDialog(
    service: ServiceListing,
    isRequest: Boolean,
    packages: List<ServicePackage>,
    showPackages: Boolean,
    selectedTier: Int,
    onSelectTier: (Int) -> Unit,
    requirements: String,
    onRequirementsChange: (String) -> Unit,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val chosen = if (showPackages) packages[selectedTier.coerceIn(0, packages.lastIndex)] else packages.first()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(Radius.xl),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Text(
                    text = if (isRequest) "Изпрати оферта" else "Изпрати запитване",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(18.dp))
                if (showPackages) {
                    PackageTabs(packages = packages, selected = selectedTier, onSelect = onSelectTier)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.md))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isRequest) "Бюджет" else "Цена",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (chosen.priceEur > 0) {
                            PriceLabel(amountEur = chosen.priceEur, unit = service.priceUnitShort())
                        } else {
                            Text("По договаряне", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isRequest) "Желан срок" else "Срок",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (chosen.days <= 0) "По договорка" else formatDaysFull(chosen.days),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = requirements,
                    onValueChange = onRequirementsChange,
                    label = { Text(if (isRequest) "Вашето предложение" else "Какво желаете да бъде изпълнено?") },
                    placeholder = {
                        Text(
                            if (isRequest) "Опишете опита си, цената и кога можете да започнете…"
                            else "Опишете адреса, срока и детайлите на задачата…"
                        )
                    },
                    supportingText = {
                        Text(
                            text = "${requirements.length} / 1000",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    },
                    isError = error != null,
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(Radius.sm),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_requirements_input")
                )
                AnimatedVisibility(visible = error != null) {
                    InlineMessage(
                        text = error.orEmpty(),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTextButton(text = "Отказ", onClick = onDismiss)
                    Spacer(modifier = Modifier.width(8.dp))
                    AppButton(
                        text = if (isRequest) "Изпрати офертата" else "Изпрати запитването",
                        onClick = onConfirm,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("confirm_order_btn")
                    )
                }
            }
        }
    }
}

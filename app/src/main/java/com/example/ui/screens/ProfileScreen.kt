package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.analytics.ListingBasicStats
import com.example.data.local.AppPreferences
import com.example.data.monetization.SubscriptionPlan
import com.example.data.monetization.SubscriptionPolicy
import com.example.data.remote.ListingStatus
import com.example.data.remote.ProfileReview
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.resolvedListingStatus
import com.example.data.safety.LegalLinks
import com.example.ui.UiState
import com.example.ui.components.PortfolioGrid
import com.example.ui.components.ListingStatusSelector
import com.example.ui.components.AppTextButton
import com.example.ui.components.countLabel
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.Base64Photo
import com.example.ui.components.ButtonTone
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FullScreenDialog
import com.example.ui.components.HairlineDivider
import com.example.ui.components.HiddenListingNotice
import com.example.ui.components.IconCircleButton
import com.example.ui.components.InfoRow
import com.example.ui.components.InlineMessage
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.MultiCategorySubcategoryPickerDialog
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.PillTone
import com.example.ui.components.ProfileReviewCard
import com.example.ui.components.ProfileReviewsHeaderCard
import com.example.ui.components.RatingStars
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SegmentItem
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.PlaceQuickPicks
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.StatusBarScrim
import com.example.ui.components.StatusPill
import com.example.ui.components.TabHeader
import com.example.ui.components.TagChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatEuro
import com.example.ui.components.ReportBugFallbackDialog
import com.example.ui.components.SUPPORT_EMAIL
import com.example.ui.components.reportBugByEmail
import com.example.ui.components.tagIf
import com.example.ui.theme.IconSize
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import kotlinx.coroutines.launch
import java.util.Locale

/** LazyColumn index of the section tabs: header, hero, about, notifications, tabs. */
private const val TABS_ITEM_INDEX = 4

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentUserId: String,
    userEmail: String?,
    profile: UserProfile,
    myServicesState: UiState<List<ServiceListing>>,
    allServicesState: UiState<List<ServiceListing>>,
    profileReviews: List<ProfileReview>,
    ownerRatings: Map<String, UserRatingSummary>,
    favoriteIds: Set<String>,
    messagesCount: Int,
    pendingOrdersCount: Int = 0,
    completedOrdersCount: Int = 0,
    onOpenMessages: () -> Unit = {},
    requestedProfileSection: Int? = null,
    onConsumeRequestedProfileSection: () -> Unit = {},
    appPreferences: AppPreferences = AppPreferences(),
    hasNotificationPermission: Boolean = true,
    isPushRegistered: Boolean = false,
    onRequestNotificationPermission: () -> Unit = {},
    onToggleNotifyMessages: (Boolean) -> Unit = {},
    onToggleNotifyOrders: (Boolean) -> Unit = {},
    onToggleNotifyReviews: (Boolean) -> Unit = {},
    onToggleNotifySystem: (Boolean) -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onUpdateProfile: (
        displayName: String,
        headline: String,
        city: String,
        bio: String,
        skills: List<String>,
        hourlyRateBgn: Int,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        portfolioDescription: String,
        portfolioImages: List<String>
    ) -> Unit,
    onServiceClick: (String) -> Unit,
    onEditService: (String) -> Unit,
    onUpdateServiceStatus: (String, ListingStatus) -> Unit = { _, _ -> },
    onDeleteService: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteAccount: () -> Unit = {},
    /** The person's dealings with the business directory, above the account card. */
    directoryCard: (@Composable (Modifier) -> Unit)? = null,
    /** The person's reports and the people they have blocked. */
    safetyCard: (@Composable (Modifier) -> Unit)? = null,
    onReportReview: ((ProfileReview) -> Unit)? = null,
    legalLinks: LegalLinks = LegalLinks.CURRENT,
    businessCard: (@Composable (Modifier) -> Unit)? = null,
    basicListingStats: Map<String, ListingBasicStats> = emptyMap(),
    sponsoredListingIds: Set<String> = emptySet(),
    effectivePlan: SubscriptionPlan = SubscriptionPlan.BASIC,
    onBoostListing: ((String) -> Unit)? = null,
    onUpgradePlan: (() -> Unit)? = null
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    // "Добави снимки" opens the editor already scrolled to the portfolio part.
    var editAtPortfolio by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }
    var showCapLimitDialog by remember { mutableStateOf(false) }
    var portfolioPreviewIndex by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current

    LaunchedEffect(requestedProfileSection) {
        val target = requestedProfileSection
        if (target != null && target in 0..2) {
            selectedSection = target
            onConsumeRequestedProfileSection()
            listState.scrollToItem(TABS_ITEM_INDEX)
        }
    }

    val favoriteServices = remember(allServicesState, favoriteIds) {
        val all = (allServicesState as? UiState.Success)?.data.orEmpty()
        all.filter { it.id in favoriteIds }
    }
    val myRatingSummary = remember(profileReviews) {
        if (profileReviews.isEmpty()) UserRatingSummary()
        else UserRatingSummary(
            averageRating = profileReviews.map { it.rating }.average(),
            reviewCount = profileReviews.size
        )
    }
    val userRole = UserRole.fromKey(profile.role)
    val myServicesList = (myServicesState as? UiState.Success)?.data.orEmpty()
    val myServicesCount = (myServicesState as? UiState.Success)?.data?.size
    val activeListingsCount = remember(myServicesList) {
        SubscriptionPolicy.activeListingsCount(myServicesList)
    }
    val completion = remember(profile) { profileCompletion(profile) }
    val pickedLabels = remember(profile.interestedCategories, profile.customServices, profile.skills) {
        val cats = profile.interestedCategories.mapNotNull { key ->
            ServiceCategory.entries.firstOrNull { it.name == key }?.displayName
        }
        (cats + profile.customServices + profile.skills).distinct().take(24)
    }

    val openSection: (Int) -> Unit = { index ->
        selectedSection = index
        scope.launch {
            if (reduced) listState.scrollToItem(TABS_ITEM_INDEX) else listState.animateScrollToItem(TABS_ITEM_INDEX)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item(key = "header") {
                TabHeader(
                    title = "Профил",
                    actions = {
                        IconCircleButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Редактирай профила",
                            onClick = {
                                editAtPortfolio = false
                                showEditDialog = true
                            },
                            modifier = Modifier.testTag("profile_edit_btn")
                        )
                    }
                )
            }

            item(key = "hero") {
                ProfileHeroCard(
                    profile = profile,
                    roleLabel = userRole.displayName,
                    ratingSummary = myRatingSummary,
                    listingsCount = myServicesCount,
                    pendingOrdersCount = pendingOrdersCount,
                    completedOrdersCount = completedOrdersCount,
                    profileComplete = completion.missing.isEmpty(),
                    favoritesCount = favoriteServices.size,
                    messagesCount = messagesCount,
                    onOpenListings = { openSection(0) },
                    onOpenOrders = onOpenOrders,
                    onOpenMessages = onOpenMessages,
                    onOpenFavorites = { openSection(1) },
                    onOpenReviews = { openSection(2) },
                    modifier = Modifier.padding(horizontal = Space.screen)
                )
            }

            item(key = "about") {
                Column(
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (completion.missing.isNotEmpty()) {
                        CompleteProfileCard(
                            completion = completion,
                            onEdit = {
                                editAtPortfolio = false
                                showEditDialog = true
                            }
                        )
                    }
                    AboutCard(
                        profile = profile,
                        chips = pickedLabels,
                        offersServices = userRole != UserRole.SEEKER,
                        onOpenPortfolio = { portfolioPreviewIndex = it },
                        onEditProfile = {
                            editAtPortfolio = true
                            showEditDialog = true
                        }
                    )
                    businessCard?.invoke(Modifier.fillMaxWidth())
                }
            }

            item(key = "notifications") {
                NotificationSettingsCard(
                    appPreferences = appPreferences,
                    hasNotificationPermission = hasNotificationPermission,
                    isPushRegistered = isPushRegistered,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onOpenNotifications = onOpenNotifications,
                    onToggleNotifyMessages = onToggleNotifyMessages,
                    onToggleNotifyOrders = onToggleNotifyOrders,
                    onToggleNotifyReviews = onToggleNotifyReviews,
                    onToggleNotifySystem = onToggleNotifySystem,
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .padding(top = 12.dp)
                )
            }

            item(key = "tabs") {
                val myCount = myServicesCount ?: 0
                SegmentedTabs(
                    items = listOf(
                        SegmentItem(
                            label = if (myCount > 0) "Обяви ($myCount)" else "Обяви",
                            tag = "profile_my_services_tab",
                            icon = Icons.Rounded.WorkOutline
                        ),
                        SegmentItem(
                            label = if (favoriteServices.isNotEmpty()) "Любими (${favoriteServices.size})" else "Любими",
                            tag = "profile_favorites_tab",
                            icon = Icons.Rounded.FavoriteBorder
                        ),
                        SegmentItem(
                            label = if (profileReviews.isNotEmpty()) "Отзиви (${profileReviews.size})" else "Отзиви",
                            tag = "profile_reviews_tab",
                            icon = Icons.Rounded.RateReview
                        )
                    ),
                    selectedIndex = selectedSection,
                    onSelect = { selectedSection = it },
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .padding(top = 24.dp, bottom = 6.dp)
                )
            }

            when (selectedSection) {
                0 -> when (myServicesState) {
                    is UiState.Loading -> {
                        items(2, key = { "my_skeleton_$it" }) {
                            ListingCardSkeleton(
                                modifier = Modifier.padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                    is UiState.Error -> {
                        item(key = "my_error") {
                            ErrorStateCard(
                                message = myServicesState.message,
                                modifier = Modifier.padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (myServicesState.data.isEmpty()) {
                            item(key = "my_empty") {
                                EmptyState(
                                    title = "Нямате публикувани обяви",
                                    subtitle = "Публикувайте първата си услуга или заявка.",
                                    art = { SceneIllustration(SceneArt.Listings, it) },
                                    actionLabel = "Публикувай услуга",
                                    onAction = onNavigateToCreate,
                                    actionTag = "profile_empty_create_btn",
                                    modifier = Modifier.padding(horizontal = Space.screen)
                                )
                            }
                        } else {
                            items(myServicesState.data, key = { "my_${it.id}" }) { service ->
                                ServiceListingCard(
                                    service = service,
                                    isFavorite = service.id in favoriteIds,
                                    isOwnListing = true,
                                    onClick = { onServiceClick(service.id) },
                                    onToggleFavorite = { onToggleFavorite(service.id) },
                                    ownerRating = ownerRatings[service.ownerId],
                                    showStatusBadge = true,
                                    isSponsored = service.id in sponsoredListingIds,
                                    ownerFooterSlot = {
                                        OwnListingFooter(
                                            service = service,
                                            stats = basicListingStats[service.id],
                                            isSponsored = service.id in sponsoredListingIds,
                                            onBoost = onBoostListing?.let { cb -> { cb(service.id) } },
                                            onUpdateStatus = { status ->
                                                val alreadyActive = service.resolvedListingStatus() == ListingStatus.ACTIVE
                                                if (status == ListingStatus.ACTIVE &&
                                                    !SubscriptionPolicy.canPublishOrActivate(
                                                        effectivePlan,
                                                        activeListingsCount,
                                                        alreadyActive
                                                    )
                                                ) {
                                                    showCapLimitDialog = true
                                                } else {
                                                    onUpdateServiceStatus(service.id, status)
                                                }
                                            },
                                            onEdit = { onEditService(service.id) },
                                            onDelete = { deleteCandidateId = service.id }
                                        )
                                    },
                                    modifier = Modifier
                                        .then(if (reduced) Modifier else Modifier.animateItem())
                                        .padding(horizontal = Space.screen, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (favoriteServices.isEmpty()) {
                        item(key = "fav_empty") {
                            EmptyState(
                                title = "Нямате запазени любими обяви",
                                subtitle = "Докоснете сърцето на обява и тя ще се появи тук.",
                                art = { SceneIllustration(SceneArt.Favorites, it) },
                                modifier = Modifier.padding(horizontal = Space.screen)
                            )
                        }
                    } else {
                        items(favoriteServices, key = { "fav_${it.id}" }) { service ->
                            ServiceListingCard(
                                service = service,
                                isFavorite = true,
                                isOwnListing = service.ownerId == currentUserId,
                                onClick = { onServiceClick(service.id) },
                                onToggleFavorite = { onToggleFavorite(service.id) },
                                ownerRating = ownerRatings[service.ownerId],
                                modifier = Modifier
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                                    .padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                }

                else -> {
                    item(key = "reviews_header") {
                        ProfileReviewsHeaderCard(
                            summary = myRatingSummary,
                            canWriteReview = false,
                            hasExistingOwnReview = false,
                            onWriteReviewClick = {},
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 6.dp)
                        )
                    }
                    if (profileReviews.isEmpty()) {
                        item(key = "reviews_empty") {
                            EmptyState(
                                title = "Все още нямате отзиви",
                                subtitle = "Оценките от завършени поръчки се появяват тук.",
                                art = { SceneIllustration(SceneArt.Reviews, it) },
                                modifier = Modifier.padding(horizontal = Space.screen)
                            )
                        }
                    } else {
                        items(profileReviews, key = { "review_${it.id}" }) { review ->
                            ProfileReviewCard(
                                review = review,
                                isOwnReview = false,
                                onReport = onReportReview?.let { report -> { report(review) } },
                                modifier = Modifier
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                                    .padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (directoryCard != null) {
                item(key = "directory") {
                    directoryCard(
                        Modifier
                            .padding(horizontal = Space.screen)
                            .padding(top = 24.dp)
                    )
                }
            }

            if (safetyCard != null) {
                item(key = "safety") {
                    safetyCard(
                        Modifier
                            .padding(horizontal = Space.screen)
                            .padding(top = 24.dp)
                    )
                }
            }

            item(key = "account") {
                AccountCard(
                    userEmail = userEmail,
                    legalLinks = legalLinks,
                    onDeleteAccount = onDeleteAccount,
                    onSignOut = { showSignOutConfirm = true },
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .padding(top = 24.dp)
                )
            }
        }

        StatusBarScrim(modifier = Modifier.align(Alignment.TopCenter))
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            focusPortfolio = editAtPortfolio,
            onSave = { name, headline, city, bio, skills, rate, phone, role, cats, customSvcs, portfolioDesc, portfolioImgs ->
                showEditDialog = false
                onUpdateProfile(name, headline, city, bio, skills, rate, phone, role, cats, customSvcs, portfolioDesc, portfolioImgs)
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
            title = { Text("Изход от профила") },
            text = { Text("Искате ли да излезете от вашия Google профил?") },
            confirmButton = {
                AppButton(
                    text = "Излез",
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("confirm_signout_btn")
                )
            },
            dismissButton = {
                AppTextButton(text = "Отказ", onClick = { showSignOutConfirm = false })
            }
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
                        "(имате $activeListingsCount активни). Можете да спрете или изтриете друга активна обява, или да надградите плана."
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
                        modifier = Modifier.testTag("profile_cap_limit_upgrade_btn")
                    )
                }
            },
            dismissButton = {
                AppTextButton(text = "Разбрах", onClick = { showCapLimitDialog = false })
            }
        )
    }

    val pendingDeleteId = deleteCandidateId
    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Изтриване на обява") },
            text = { Text("Сигурни ли сте, че искате да изтриете тази обява?") },
            confirmButton = {
                AppButton(
                    text = "Изтрий",
                    onClick = {
                        deleteCandidateId = null
                        onDeleteService(pendingDeleteId)
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("profile_confirm_delete_btn")
                )
            },
            dismissButton = {
                AppTextButton(text = "Отказ", onClick = { deleteCandidateId = null })
            }
        )
    }

    val previewIndex = portfolioPreviewIndex
    if (previewIndex != null) {
        PhotoViewerDialog(
            images = profile.portfolioImages,
            startIndex = previewIndex,
            onDismiss = { portfolioPreviewIndex = null }
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Hero, about and completion
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeroCard(
    profile: UserProfile,
    roleLabel: String,
    ratingSummary: UserRatingSummary,
    listingsCount: Int?,
    pendingOrdersCount: Int,
    completedOrdersCount: Int,
    profileComplete: Boolean,
    favoritesCount: Int,
    messagesCount: Int,
    onOpenListings: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenReviews: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    name = profile.displayName,
                    size = 72.dp,
                    photoUrl = profile.photoUrl.takeIf { it.isNotBlank() }
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.displayName.ifBlank { "Вашият профил" },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.headline.isNotBlank()) {
                        Text(
                            text = profile.headline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = roleLabel, tone = PillTone.Primary, compact = true)
                        val city = profile.city.trim()
                        if (city.isNotEmpty()) {
                            StatusPill(text = city, icon = Icons.Rounded.LocationOn, compact = true)
                        }
                        if (profileComplete) {
                            StatusPill(
                                text = "Пълен профил",
                                tone = PillTone.Success,
                                icon = Icons.Rounded.CheckCircle,
                                compact = true,
                                modifier = Modifier.testTag("profile_complete_pill")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            if (ratingSummary.reviewCount > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(onClickLabel = "Виж отзивите", role = Role.Button, onClick = onOpenReviews)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RatingStars(rating = ratingSummary.averageRating, starSize = 16.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", ratingSummary.averageRating),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = " · " + if (ratingSummary.reviewCount == 1) "1 отзив" else "${ratingSummary.reviewCount} отзива",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Нов профил. Оценките от завършени поръчки ще се появят тук.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (completedOrdersCount > 0) {
                Text(
                    text = countLabel(completedOrdersCount, "завършена поръчка", "завършени поръчки"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .testTag("profile_completed_orders")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            ProfileStat(
                value = listingsCount?.toString() ?: "–",
                label = "Обяви",
                onClick = onOpenListings,
                modifier = Modifier.weight(1f)
            )
            StatDivider()
            ProfileStat(
                value = pendingOrdersCount.toString(),
                label = "Поръчки",
                onClick = onOpenOrders,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_orders_stat")
            )
            StatDivider()
            ProfileStat(
                value = favoritesCount.toString(),
                label = "Любими",
                onClick = onOpenFavorites,
                modifier = Modifier.weight(1f)
            )
            StatDivider()
            ProfileStat(
                value = messagesCount.toString(),
                label = "Чатове",
                onClick = onOpenMessages,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = 14.dp)
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.extended.cardBorder)
    )
}

@Composable
private fun ProfileStat(
    value: String,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.sm))
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 12.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * What others learn about you, in labelled parts: about, rate and contact, services, portfolio.
 * Each part shows only when it has content; a provider with no portfolio yet gets a short
 * invitation to add photos instead of an empty heading.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutCard(
    profile: UserProfile,
    chips: List<String>,
    offersServices: Boolean,
    onOpenPortfolio: (Int) -> Unit,
    onEditProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPortfolio = profile.portfolioDescription.isNotBlank() || profile.portfolioImages.isNotEmpty()
    val parts = buildList<@Composable () -> Unit> {
        if (profile.bio.isNotBlank()) {
            add {
                ProfilePart(title = "За мен") {
                    Text(text = profile.bio, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (profile.hourlyRateBgn > 0 || profile.phone.isNotBlank()) {
            add {
                ProfilePart(title = "Ставка и контакт") {
                    if (profile.hourlyRateBgn > 0) {
                        InfoRow(
                            icon = Icons.Rounded.Payments,
                            label = "Ставка",
                            value = "${formatEuro(profile.hourlyRateBgn)} / час"
                        )
                    }
                    if (profile.phone.isNotBlank()) {
                        InfoRow(icon = Icons.Rounded.Phone, label = "Телефон", value = profile.phone)
                    }
                }
            }
        }
        if (chips.isNotEmpty()) {
            add {
                ProfilePart(title = "Услуги и умения") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chips.forEach { label -> TagChip(text = label) }
                    }
                }
            }
        }
        if (hasPortfolio || offersServices) {
            add {
                ProfilePart(title = "Портфолио") {
                    if (profile.portfolioDescription.isNotBlank()) {
                        Text(
                            text = profile.portfolioDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (profile.portfolioImages.isNotEmpty()) {
                        PortfolioGrid(
                            images = profile.portfolioImages,
                            onOpen = onOpenPortfolio,
                            tagPrefix = "profile_portfolio_"
                        )
                    } else {
                        PortfolioInvite(onAdd = onEditProfile)
                    }
                }
            }
        }
    }
    if (parts.isEmpty()) return
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column {
            parts.forEachIndexed { index, part ->
                if (index > 0) HairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                part()
            }
        }
    }
}

@Composable
private fun ProfilePart(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

/** Empty portfolio: what photos do for a provider, and the one step to add them. */
@Composable
private fun PortfolioInvite(onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Radius.sm))
                .background(MaterialTheme.extended.offerContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(IconSize.lg)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Снимки от завършени проекти помагат на клиентите да ви изберат.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
    AppOutlinedButton(
        text = "Добави снимки",
        onClick = onAdd,
        leadingIcon = Icons.Rounded.AddPhotoAlternate,
        height = ControlHeight.medium,
        modifier = Modifier.testTag("profile_add_portfolio_btn")
    )
}

private data class ProfileCompletion(val done: Int, val total: Int, val missing: List<String>) {
    val fraction: Float get() = if (total == 0) 1f else done / total.toFloat()
}

/** Which public details a profile still lacks; providers are also asked for skills and portfolio. */
private fun profileCompletion(profile: UserProfile): ProfileCompletion {
    val offersServices = UserRole.fromKey(profile.role) != UserRole.SEEKER
    val checks = buildList {
        add("професия" to profile.headline.isNotBlank())
        add("населено място" to (profile.city.isNotBlank() && profile.city != ServiceCatalog.ALL_LOCATIONS))
        add("описание" to profile.bio.isNotBlank())
        add("телефон" to profile.phone.isNotBlank())
        if (offersServices) {
            add(
                "умения" to (profile.interestedCategories.isNotEmpty() ||
                    profile.customServices.isNotEmpty() || profile.skills.isNotEmpty())
            )
            add("портфолио" to (profile.portfolioImages.isNotEmpty() || profile.portfolioDescription.isNotBlank()))
        }
    }
    return ProfileCompletion(
        done = checks.count { it.second },
        total = checks.size,
        missing = checks.filterNot { it.second }.map { it.first }
    )
}

private fun joinWithAnd(parts: List<String>): String = when (parts.size) {
    0 -> ""
    1 -> parts[0]
    else -> parts.dropLast(1).joinToString(", ") + " и " + parts.last()
}

@Composable
private fun CompleteProfileCard(
    completion: ProfileCompletion,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = completion.fraction,
        animationSpec = tween(if (reduced) 0 else Motion.SLOW, easing = Motion.EmphasizedDecelerate),
        label = "profile_completion"
    )
    val percent = (completion.fraction * 100).toInt()
    AppCard(
        color = MaterialTheme.extended.requestContainer,
        border = null,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Профилът е попълнен на $percent%",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.extended.onRequestContainer
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                drawStopIndicator = {},
                gapSize = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(Radius.pill))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Добавете ${joinWithAnd(completion.missing)}, за да изглежда профилът ви по-надеждно.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.extended.onRequestContainer
            )
            Spacer(modifier = Modifier.height(12.dp))
            AppButton(
                text = "Допълни профила",
                onClick = onEdit,
                tone = ButtonTone.Secondary,
                leadingIcon = Icons.Rounded.Edit,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("profile_complete_btn")
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Settings, own listings and account
// ---------------------------------------------------------------------------------------------

@Composable
private fun NotificationSettingsCard(
    appPreferences: AppPreferences,
    hasNotificationPermission: Boolean,
    isPushRegistered: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleNotifyMessages: (Boolean) -> Unit,
    onToggleNotifyOrders: (Boolean) -> Unit,
    onToggleNotifyReviews: (Boolean) -> Unit,
    onToggleNotifySystem: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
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
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Настройки за известия",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(4.dp))
                when {
                    !hasNotificationPermission ->
                        StatusPill(text = "Нужно е разрешение", tone = PillTone.Danger, compact = true)
                    isPushRegistered ->
                        StatusPill(text = "Активни", tone = PillTone.Success, compact = true)
                    else ->
                        StatusPill(text = "Готови", tone = PillTone.Neutral, compact = true)
                }
            }
            if (!hasNotificationPermission) {
                AppButton(
                    text = "Разреши",
                    onClick = onRequestNotificationPermission,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("profile_enable_push_btn")
                )
            } else {
                AppTextButton(
                    text = "Център",
                    onClick = onOpenNotifications,
                    trailingIcon = Icons.Rounded.ChevronRight,
                    contentDescription = "Център за известия",
                    modifier = Modifier.testTag("profile_open_notifications_btn")
                )
            }
        }
        HairlineDivider()
        Spacer(modifier = Modifier.height(4.dp))
        NotificationToggleRow(
            icon = Icons.AutoMirrored.Rounded.Chat,
            title = "Съобщения и отговори",
            checked = appPreferences.notifyMessages,
            onCheckedChange = onToggleNotifyMessages,
            tag = "pref_notify_messages"
        )
        NotificationToggleRow(
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            title = "Нови заявки и статус на поръчки",
            checked = appPreferences.notifyOrders,
            onCheckedChange = onToggleNotifyOrders,
            tag = "pref_notify_orders"
        )
        NotificationToggleRow(
            icon = Icons.Rounded.Star,
            title = "Оценки и отзиви",
            checked = appPreferences.notifyReviews,
            onCheckedChange = onToggleNotifyReviews,
            tag = "pref_notify_reviews"
        )
        NotificationToggleRow(
            icon = Icons.Rounded.Info,
            title = "Системни известия",
            checked = appPreferences.notifySystem,
            onCheckedChange = onToggleNotifySystem,
            tag = "pref_notify_system"
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

/** The whole row toggles, so the target is the full width rather than the 52dp switch. */
@Composable
private fun NotificationToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(tag)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnListingFooter(
    service: ServiceListing,
    stats: ListingBasicStats? = null,
    isSponsored: Boolean = false,
    onBoost: (() -> Unit)? = null,
    onUpdateStatus: (ListingStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val currentStatus = service.resolvedListingStatus()
    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val views = stats?.viewsCount ?: 0
        val messages = stats?.messagesCount ?: 0
        Surface(
            shape = RoundedCornerShape(Radius.sm),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Прегледи: $views · Съобщения/запитвания: $messages",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        if (service.hiddenByModerator) {
            HiddenListingNotice(reason = service.hiddenReason, isOwner = true)
        } else {
            Text(
                text = "Статус на обявата",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ListingStatusSelector(
                current = currentStatus,
                onSelect = onUpdateStatus,
                tagPrefix = "profile_status_${service.id}_"
            )
        }
        // Quiet text actions: the card itself opens the listing, so these stay secondary.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!service.hiddenByModerator && onBoost != null) {
                AppTextButton(
                    text = if (isSponsored) "Спонсорирано" else "Промотирай",
                    onClick = onBoost,
                    leadingIcon = if (isSponsored) Icons.Rounded.Campaign else Icons.Rounded.RocketLaunch,
                    color = if (isSponsored) MaterialTheme.extended.highlight else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("profile_boost_${service.id}")
                )
            }
            AppTextButton(
                text = "Изтрий",
                onClick = onDelete,
                leadingIcon = Icons.Rounded.DeleteOutline,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("profile_delete_${service.id}")
            )
            if (!service.hiddenByModerator) {
                AppTextButton(
                    text = "Редактирай",
                    onClick = onEdit,
                    leadingIcon = Icons.Rounded.Edit,
                    modifier = Modifier.testTag("profile_edit_service_${service.id}")
                )
            }
        }
    }
}

@Composable
private fun AccountCard(
    userEmail: String?,
    legalLinks: LegalLinks,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBugFallback by remember { mutableStateOf(false) }

    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Text(
                text = "Акаунт",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { heading() }
            )
            if (!userEmail.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Влезли сте като $userEmail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LegalLinkRows(links = legalLinks)
            LinkRow(
                icon = Icons.Rounded.BugReport,
                title = "Съобщи за грешка",
                body = "Пишете ни на $SUPPORT_EMAIL",
                onClick = { if (!reportBugByEmail(context)) showBugFallback = true },
                tag = "profile_report_bug",
                trailing = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Отваря приложение за имейл",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            LinkRow(
                icon = Icons.Rounded.DeleteForever,
                title = "Изтриване на акаунта",
                body = "Какво се изтрива и какво остава",
                onClick = onDeleteAccount,
                tag = "profile_delete_account",
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(8.dp))
            AppOutlinedButton(
                text = "Изход от профила",
                onClick = onSignOut,
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                contentColor = MaterialTheme.colorScheme.error,
                height = ControlHeight.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("profile_signout_btn")
            )
        }
    }

    if (showBugFallback) {
        ReportBugFallbackDialog(onDismiss = { showBugFallback = false })
    }
}

// ---------------------------------------------------------------------------------------------
// Edit profile (full screen)
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    focusPortfolio: Boolean = false,
    onSave: (
        displayName: String,
        headline: String,
        city: String,
        bio: String,
        skills: List<String>,
        hourlyRateBgn: Int,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        portfolioDescription: String,
        portfolioImages: List<String>
    ) -> Unit
) {
    // The saved place as it is; never replaced by a default city.
    val initialCity = remember {
        profile.city.takeIf { it.isNotBlank() && it != ServiceCatalog.ALL_LOCATIONS }.orEmpty()
    }
    val initialCustomText = remember { (profile.customServices + profile.skills).distinct().joinToString(", ") }
    val initialRateText = remember { if (profile.hourlyRateBgn > 0) profile.hourlyRateBgn.toString() else "" }
    val initialCategories = remember {
        profile.interestedCategories.mapNotNull { key -> ServiceCategory.entries.firstOrNull { it.name == key } }
    }

    var displayName by remember { mutableStateOf(profile.displayName) }
    var headline by remember { mutableStateOf(profile.headline) }
    var city by remember { mutableStateOf(initialCity) }
    var bio by remember { mutableStateOf(profile.bio) }
    var customServicesText by remember { mutableStateOf(initialCustomText) }
    var rateText by remember { mutableStateOf(initialRateText) }
    var phone by remember { mutableStateOf(profile.phone) }
    var role by remember { mutableStateOf(UserRole.fromKey(profile.role)) }
    val selectedCategories = remember {
        mutableStateListOf<ServiceCategory>().apply { addAll(initialCategories) }
    }
    var portfolioDescription by remember { mutableStateOf(profile.portfolioDescription) }
    var portfolioImages by remember { mutableStateOf(profile.portfolioImages) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showCityPicker by remember { mutableStateOf(false) }
    var showCatalogPicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var portfolioTop by remember { mutableIntStateOf(-1) }
    var scrolledToPortfolio by remember { mutableStateOf(false) }
    LaunchedEffect(portfolioTop) {
        if (focusPortfolio && portfolioTop > 0 && !scrolledToPortfolio) {
            scrolledToPortfolio = true
            scrollState.animateScrollTo(portfolioTop)
        }
    }

    val isDirty = displayName != profile.displayName ||
        headline != profile.headline ||
        city != initialCity ||
        bio != profile.bio ||
        customServicesText != initialCustomText ||
        rateText != initialRateText ||
        phone != profile.phone ||
        role != UserRole.fromKey(profile.role) ||
        selectedCategories.toList() != initialCategories ||
        portfolioDescription != profile.portfolioDescription ||
        portfolioImages != profile.portfolioImages

    val requestClose: () -> Unit = { if (isDirty) showDiscardConfirm = true else onDismiss() }

    val save: () -> Unit = {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            errorMsg = "Името трябва да е поне 2 символа."
            scope.launch { scrollState.animateScrollTo(0) }
        } else if (city.isBlank()) {
            errorMsg = "Изберете населено място или обхват на работа."
            scope.launch { scrollState.animateScrollTo(0) }
        } else {
            val parsedCustom = customServicesText.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(30)
            val rate = (rateText.toIntOrNull() ?: 0).coerceIn(0, 5000)
            onSave(
                cleanName,
                headline.trim(),
                city,
                bio.trim(),
                parsedCustom,
                rate,
                phone.trim(),
                role,
                selectedCategories.toList(),
                parsedCustom,
                portfolioDescription.trim(),
                portfolioImages
            )
        }
    }

    FullScreenDialog(onDismissRequest = requestClose) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = requestClose,
                    modifier = Modifier.testTag("edit_profile_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Затвори")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Редакция на профила",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Профил и портфолио",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HairlineDivider()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = Space.screen)
                    .padding(bottom = 24.dp)
            ) {
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    InlineMessage(text = errorMsg.orEmpty())
                }

                FormSection(title = "Основни данни") {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = {
                            if (it.length <= 60) displayName = it
                            errorMsg = null
                        },
                        label = { Text("Име или фирма") },
                        supportingText = { Text("Минимум 2 символа") },
                        isError = errorMsg != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )
                    OutlinedTextField(
                        value = headline,
                        onValueChange = { if (it.length <= 100) headline = it },
                        label = { Text("Професия или специализация") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Роля в приложението",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserRole.entries.forEach { candidate ->
                            AppFilterChip(
                                selected = role == candidate,
                                onClick = { role = candidate },
                                label = candidate.displayName
                            )
                        }
                    }
                }

                FormSection(title = "Местоположение") {
                    PickerRow(
                        icon = Icons.Rounded.LocationOn,
                        label = "Населено място",
                        value = city.ifBlank { "Изберете населено място" },
                        onClick = { showCityPicker = true },
                        tag = "edit_profile_city_btn"
                    )
                    PlaceQuickPicks(
                        selected = setOfNotNull(city.takeIf { it.isNotBlank() }),
                        anchor = city,
                        onPick = { picked ->
                            city = picked
                            errorMsg = null
                        },
                        leadingAreas = listOf(ServiceCatalog.NATIONWIDE, ServiceCatalog.REMOTE),
                        tagPrefix = "edit_profile_city_",
                        onMore = { showCityPicker = true }
                    )
                }

                FormSection(title = "Какво предлагате") {
                    PickerRow(
                        icon = Icons.Rounded.Category,
                        label = "Категории и подкатегории",
                        value = if (selectedCategories.isEmpty()) "Избери от пълния каталог"
                        else "Избрани категории: ${selectedCategories.size}",
                        onClick = { showCatalogPicker = true },
                        tag = "edit_profile_catalog_btn"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ServiceCategory.entries, key = { it.name }) { cat ->
                            val picked = cat in selectedCategories
                            AppFilterChip(
                                selected = picked,
                                onClick = {
                                    if (picked) selectedCategories.remove(cat)
                                    else selectedCategories.add(cat)
                                },
                                label = cat.displayName
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customServicesText,
                        onValueChange = { customServicesText = it },
                        label = { Text("Конкретни дейности и умения") },
                        supportingText = { Text("Разделете ги със запетая") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FormSection(title = "За вас") {
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 500) bio = it },
                        label = { Text("За мен и професионален опит") },
                        supportingText = { CharCounter(bio.length, 500) },
                        minLines = 3,
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FormSection(
                    title = "Портфолио",
                    modifier = Modifier.onGloballyPositioned { portfolioTop = it.positionInParent().y.toInt() }
                ) {
                    OutlinedTextField(
                        value = portfolioDescription,
                        onValueChange = { if (it.length <= 800) portfolioDescription = it },
                        label = { Text("Описание на портфолиото") },
                        supportingText = { CharCounter(portfolioDescription.length, 800) },
                        minLines = 3,
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                    PhotoPickerSection(
                        images = portfolioImages,
                        onImagesChanged = { portfolioImages = it },
                        title = "Портфолио снимки",
                        subtitle = "До 4 снимки"
                    )
                }

                FormSection(title = "Цена и контакт") {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Ставка на час (по желание)") },
                        suffix = { Text("€ / час") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 30) phone = it },
                        label = { Text("Телефон (по желание)") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.screen, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppOutlinedButton(
                    text = "Отказ",
                    onClick = requestClose,
                    modifier = Modifier.weight(0.4f)
                )
                AppButton(
                    text = "Запази",
                    onClick = save,
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("edit_profile_save_btn")
                )
            }
        }

        if (showDiscardConfirm) {
            AlertDialog(
                onDismissRequest = { showDiscardConfirm = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                title = { Text("Отказ от промените?") },
                text = { Text("Промените по профила няма да бъдат запазени.") },
                confirmButton = {
                    AppButton(
                        text = "Откажи промените",
                        onClick = {
                            showDiscardConfirm = false
                            onDismiss()
                        },
                        tone = ButtonTone.Danger,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("edit_profile_discard_btn")
                    )
                },
                dismissButton = {
                    AppTextButton(text = "Продължи редакцията", onClick = { showDiscardConfirm = false })
                }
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
                    errorMsg = null
                }
            },
            onDismiss = { showCityPicker = false },
            contextPlace = city
        )
    }

    if (showCatalogPicker) {
        val currentList = remember(customServicesText) {
            customServicesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }
        MultiCategorySubcategoryPickerDialog(
            selectedCategories = selectedCategories.toSet(),
            selectedSubcategories = currentList,
            onConfirm = { cats, subs ->
                selectedCategories.clear()
                selectedCategories.addAll(cats)
                customServicesText = subs.joinToString(", ")
            },
            onDismiss = { showCatalogPicker = false }
        )
    }
}

@Composable
private fun FormSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() }
        )
        content()
    }
}

@Composable
internal fun PickerRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.sm),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .tagIf(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CharCounter(length: Int, max: Int) {
    Text(
        text = "$length / $max",
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.End
    )
}

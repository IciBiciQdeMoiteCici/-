package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.portfolio.PortfolioProject
import com.example.data.remote.ChatThread
import com.example.data.remote.ProfileReview
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.safety.DeletedPerson
import com.example.data.schedule.ProviderAvailabilitySettings
import com.example.data.schedule.ScheduleValidator
import com.example.ui.components.PortfolioGrid
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.Base64Photo
import com.example.ui.components.ClosedBar
import com.example.ui.components.EmptyState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.PersonMenu
import com.example.ui.components.PersonSafety
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.PillTone
import com.example.ui.components.ProfileReviewCard
import com.example.ui.components.ProfileReviewDialog
import com.example.ui.components.ProfileReviewsHeaderCard
import com.example.ui.components.RatingStars
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SegmentItem
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.ServiceCompletionBanner
import com.example.ui.components.ServiceCompletionRatingDialog
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TagChip
import com.example.ui.components.UserAvatar
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.formatEuro
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    currentUserId: String,
    targetUserId: String,
    publicProfile: UserProfile?,
    userListings: List<ServiceListing>,
    profileReviews: List<ProfileReview>,
    ownerRatings: Map<String, UserRatingSummary>,
    favoriteIds: Set<String>,
    thread: ChatThread? = null,
    isSavingReview: Boolean,
    onBack: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onMarkServiceCompleted: (peerId: String, peerName: String, serviceTitle: String) -> Unit = { _, _, _ -> },
    onConfirmServiceCompletion: (peerId: String, peerName: String, serviceTitle: String) -> Unit = { _, _, _ -> },
    onMarkCompletionPromptHandled: (String) -> Unit = {},
    onSubmitProfileReview: (rating: Int, orderContext: String, comment: String) -> Unit,
    onDeleteProfileReview: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Reporting and blocking this person. Null for one's own profile. */
    safety: PersonSafety? = null,
    onReportReview: ((ProfileReview) -> Unit)? = null,
    structuredPortfolio: List<PortfolioProject> = emptyList(),
    availability: ProviderAvailabilitySettings? = null,
    sponsoredListingIds: Set<String> = emptySet(),
    onBookSlot: (() -> Unit)? = null,
    onContactClicked: ((String) -> Unit)? = null,
    onListingImpression: ((ServiceListing) -> Unit)? = null
) {
    BackHandler(onBack = onBack)

    if (safety?.hasLeft == true) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AppTopBar(title = "Профил", onBack = onBack, backTag = "public_profile_back_btn")
            EmptyState(
                title = "Профилът е изтрит",
                subtitle = DeletedPerson.MESSAGE,
                art = { SceneIllustration(SceneArt.People, it) },
                modifier = Modifier
                    .padding(horizontal = Space.screen)
                    .testTag("public_profile_left")
            )
        }
        return
    }

    val context = LocalContext.current
    var viewerPhotos by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showCompletionRatingDialog by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current

    val ratingSummary = remember(profileReviews) {
        if (profileReviews.isEmpty()) UserRatingSummary()
        else UserRatingSummary(
            averageRating = profileReviews.map { it.rating }.average(),
            reviewCount = profileReviews.size
        )
    }
    val existingOwnReview = remember(profileReviews, currentUserId) {
        profileReviews.firstOrNull { it.authorId == currentUserId }
    }

    val fallbackListing = userListings.firstOrNull()
    val displayName = publicProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: fallbackListing?.ownerName?.takeIf { it.isNotBlank() }
        ?: "Потребител"
    val headline = publicProfile?.headline?.takeIf { it.isNotBlank() }
        ?: fallbackListing?.ownerTitle.orEmpty()
    val city = publicProfile?.city?.takeIf { it.isNotBlank() }
        ?: fallbackListing?.ownerCity.orEmpty()
    val phone = publicProfile?.phone?.takeIf { it.isNotBlank() }
        ?: userListings.firstOrNull { it.ownerPhone.isNotBlank() }?.ownerPhone.orEmpty()
    val role = publicProfile?.let { UserRole.fromKey(it.role) }
    val isSelf = targetUserId == currentUserId
    val defaultServiceTitle = fallbackListing?.title ?: "Изпълнена услуга"
    val showActions = !isSelf && targetUserId.isNotBlank()
    val isBlocked = safety?.isBlocked == true

    val bothConfirmed = !isSelf && thread != null &&
        currentUserId in thread.completionConfirmedBy &&
        targetUserId in thread.completionConfirmedBy
    LaunchedEffect(bothConfirmed) {
        if (!bothConfirmed) {
            showReviewDialog = false
            showCompletionRatingDialog = false
        }
    }
    LaunchedEffect(thread?.id, bothConfirmed, thread?.completionRatedByUids) {
        if (thread != null && bothConfirmed && currentUserId !in thread.completionRatedByUids) {
            showCompletionRatingDialog = true
        }
    }

    val skillLabels = remember(publicProfile) {
        val cats = publicProfile?.interestedCategories.orEmpty().mapNotNull { key ->
            ServiceCategory.entries.firstOrNull { it.name == key }?.displayName
        }
        (cats + publicProfile?.customServices.orEmpty() + publicProfile?.skills.orEmpty())
            .distinct()
            .take(24)
    }
    val bio = publicProfile?.bio.orEmpty()
    val portfolioDesc = publicProfile?.portfolioDescription.orEmpty()
    val portfolioImages = publicProfile?.portfolioImages.orEmpty()
    val allowPhone = availability?.phoneContactEnabled != false
    val allowChat = availability?.chatContactEnabled != false
    val allowBooking = !isSelf && ScheduleValidator.isBookingActionVisible(availability) && onBookSlot != null
    val hasAbout = bio.isNotBlank() || skillLabels.isNotEmpty() || (phone.isNotBlank() && allowPhone)
    val hasPortfolio = portfolioDesc.isNotBlank() || portfolioImages.isNotEmpty() || structuredPortfolio.isNotEmpty()
    val tabsIndex = 1 + (if (hasAbout) 1 else 0) + (if (hasPortfolio) 1 else 0) + (if (showActions) 1 else 0)

    val dial: () -> Unit = {
        onContactClicked?.invoke("phone")
        if (phone.isBlank()) {
            onShowMessage("Потребителят не е посочил телефонен номер в обявите си.")
        } else if (!dialPhoneNumber(context, phone)) {
            onShowMessage("Неуспешно отваряне на телефонния указател.")
        }
    }
    val openReviews: () -> Unit = {
        selectedTab = 1
        scope.launch {
            if (reduced) listState.scrollToItem(tabsIndex) else listState.animateScrollToItem(tabsIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = "Профил",
            onBack = onBack,
            backTag = "public_profile_back_btn",
            actions = { if (showActions && safety != null) PersonMenu(name = displayName, safety = safety) }
        )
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
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                item(key = "hero") {
                    PublicHeroCard(
                        displayName = displayName,
                        headline = headline,
                        city = city,
                        roleLabel = role?.displayName,
                        photoUrl = publicProfile?.photoUrl?.takeIf { it.isNotBlank() },
                        ratingSummary = ratingSummary,
                        listingsCount = userListings.size.takeIf { !isBlocked },
                        hourlyRate = publicProfile?.hourlyRateBgn ?: 0,
                        onOpenReviews = openReviews,
                        modifier = Modifier.padding(horizontal = Space.screen)
                    )
                }

                if (hasAbout) {
                    item(key = "about") {
                        PublicAboutCard(
                            bio = bio,
                            skills = skillLabels,
                            phone = if (allowPhone) phone else "",
                            onDial = dial,
                            modifier = Modifier
                                .padding(horizontal = Space.screen)
                                .padding(top = 12.dp)
                        )
                    }
                }

                if (hasPortfolio) {
                    item(key = "portfolio") {
                        PortfolioCard(
                            description = portfolioDesc,
                            images = portfolioImages,
                            projects = structuredPortfolio,
                            onOpen = { viewerPhotos = portfolioImages to it },
                            onOpenProjectPhoto = { images, idx -> viewerPhotos = images to idx },
                            modifier = Modifier
                                .padding(horizontal = Space.screen)
                                .padding(top = 12.dp)
                        )
                    }
                }

                if (showActions) {
                    item(key = "completion") {
                        ServiceCompletionBanner(
                            currentUserId = currentUserId,
                            peerId = targetUserId,
                            peerName = displayName,
                            thread = thread,
                            isBusy = isSavingReview,
                            onMarkCompleted = {
                                onMarkServiceCompleted(targetUserId, displayName, defaultServiceTitle)
                            },
                            onConfirmCompletion = {
                                onConfirmServiceCompletion(targetUserId, displayName, defaultServiceTitle)
                            },
                            onOpenRatingDialog = { showCompletionRatingDialog = true },
                            modifier = Modifier
                                .padding(horizontal = Space.screen)
                                .padding(top = 12.dp),
                            isBlocked = isBlocked
                        )
                    }
                }

                item(key = "tabs") {
                    SegmentedTabs(
                        items = listOf(
                            SegmentItem(
                                label = if (userListings.isEmpty()) "Обяви" else "Обяви (${userListings.size})",
                                tag = "public_profile_listings_tab",
                                icon = Icons.Rounded.WorkOutline
                            ),
                            SegmentItem(
                                label = if (profileReviews.isEmpty()) "Отзиви" else "Отзиви (${profileReviews.size})",
                                tag = "public_profile_reviews_tab",
                                icon = Icons.Rounded.RateReview
                            )
                        ),
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        modifier = Modifier
                            .padding(horizontal = Space.screen)
                            .padding(top = 24.dp, bottom = 6.dp)
                    )
                }

                if (selectedTab == 0) {
                    if (userListings.isEmpty()) {
                        item(key = "listings_empty") {
                            EmptyState(
                                title = if (isBlocked) "Обявите са скрити" else "Няма активни обяви",
                                subtitle = if (isBlocked) {
                                    "Блокирахте този човек и не виждате обявите му."
                                } else {
                                    "Този потребител все още няма други активни обяви."
                                },
                                art = { SceneIllustration(SceneArt.Listings, it) },
                                modifier = Modifier.padding(horizontal = Space.screen)
                            )
                        }
                    } else {
                        items(userListings, key = { "listing_${it.id}" }) { listing ->
                            LaunchedEffect(listing.id) {
                                onListingImpression?.invoke(listing)
                            }
                            ServiceListingCard(
                                service = listing,
                                isFavorite = listing.id in favoriteIds,
                                isOwnListing = listing.ownerId == currentUserId,
                                onClick = { onServiceClick(listing.id) },
                                onToggleFavorite = { onToggleFavorite(listing.id) },
                                ownerRating = ownerRatings[listing.ownerId],
                                isSponsored = listing.id in sponsoredListingIds,
                                modifier = Modifier
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                                    .padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    item(key = "reviews_header") {
                        ProfileReviewsHeaderCard(
                            summary = ratingSummary,
                            canWriteReview = !isSelf && targetUserId.isNotBlank() && bothConfirmed,
                            hasExistingOwnReview = existingOwnReview != null,
                            onWriteReviewClick = {
                                if (bothConfirmed) {
                                    showReviewDialog = true
                                }
                            },
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 6.dp)
                        )
                    }
                    if (profileReviews.isEmpty()) {
                        item(key = "reviews_empty") {
                            EmptyState(
                                title = "Все още няма отзиви",
                                subtitle = "Оценките от завършени поръчки се появяват тук.",
                                art = { SceneIllustration(SceneArt.Reviews, it) },
                                modifier = Modifier.padding(horizontal = Space.screen)
                            )
                        }
                    } else {
                        items(profileReviews, key = { "review_${it.id}" }) { review ->
                            ProfileReviewCard(
                                review = review,
                                isOwnReview = review.authorId == currentUserId,
                                onEditClick = if (bothConfirmed && review.authorId == currentUserId) {
                                    { showReviewDialog = true }
                                } else null,
                                onReport = onReportReview?.let { report -> { report(review) } },
                                modifier = Modifier
                                    .then(if (reduced) Modifier else Modifier.animateItem())
                                    .padding(horizontal = Space.screen, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (!showActions) {
                    item(key = "nav_spacer") {
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                    }
                }
            }
        }

        if (showActions && isBlocked) {
            ClosedBar(
                text = "Блокирахте този човек.",
                actionText = "Отблокирай",
                actionTag = "public_profile_unblock",
                onAction = { safety.onUnblock() }
            )
        } else if (showActions && (allowPhone || allowChat || allowBooking)) {
            PublicProfileActionBar(
                allowPhone = allowPhone,
                allowChat = allowChat,
                allowBooking = allowBooking,
                onCall = dial,
                onChat = {
                    onContactClicked?.invoke("chat")
                    val title = fallbackListing?.title ?: "Запитване към $displayName"
                    onOpenChat(targetUserId, displayName, title)
                },
                onBookSlot = onBookSlot
            )
        }
    }

    val activeViewer = viewerPhotos
    if (activeViewer != null && activeViewer.first.isNotEmpty()) {
        PhotoViewerDialog(
            images = activeViewer.first,
            startIndex = activeViewer.second,
            onDismiss = { viewerPhotos = null }
        )
    }

    if (showCompletionRatingDialog && bothConfirmed) {
        ServiceCompletionRatingDialog(
            peerName = displayName,
            defaultServiceTitle = thread.serviceTitle.takeIf { it.isNotBlank() } ?: defaultServiceTitle,
            existingReview = existingOwnReview,
            isSaving = isSavingReview,
            onSkip = {
                showCompletionRatingDialog = false
                thread.id.let(onMarkCompletionPromptHandled)
            },
            onSubmit = { rating, orderContext, comment ->
                showCompletionRatingDialog = false
                onSubmitProfileReview(rating, orderContext, comment)
                thread.id.let(onMarkCompletionPromptHandled)
            }
        )
    }

    if (showReviewDialog && bothConfirmed) {
        ProfileReviewDialog(
            targetName = displayName,
            existingReview = existingOwnReview,
            isSaving = isSavingReview,
            onDismiss = { showReviewDialog = false },
            onSubmit = { rating, orderContext, comment ->
                showReviewDialog = false
                onSubmitProfileReview(rating, orderContext, comment)
            },
            onDelete = if (existingOwnReview != null) {
                {
                    showReviewDialog = false
                    onDeleteProfileReview()
                }
            } else null
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicHeroCard(
    displayName: String,
    headline: String,
    city: String,
    roleLabel: String?,
    photoUrl: String?,
    ratingSummary: UserRatingSummary,
    /** Null while the listings are hidden, because the person is blocked. */
    listingsCount: Int?,
    hourlyRate: Int,
    onOpenReviews: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UserAvatar(name = displayName, size = 88.dp, photoUrl = photoUrl)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (headline.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (roleLabel != null || city.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (roleLabel != null) {
                        StatusPill(text = roleLabel, tone = PillTone.Primary, compact = true)
                    }
                    if (city.isNotBlank()) {
                        StatusPill(text = city, icon = Icons.Rounded.LocationOn, compact = true)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (ratingSummary.reviewCount > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(onClickLabel = "Виж отзивите", role = Role.Button, onClick = onOpenReviews)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                    text = "Нов профил, без отзиви все още",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HairlineDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            PublicStat(value = listingsCount?.toString() ?: "–", label = "Обяви", modifier = Modifier.weight(1f))
            PublicStatDivider()
            PublicStat(
                value = ratingSummary.reviewCount.toString(),
                label = "Отзиви",
                onClick = onOpenReviews,
                modifier = Modifier.weight(1f)
            )
            PublicStatDivider()
            PublicStat(
                value = if (hourlyRate > 0) formatEuro(hourlyRate) else "–",
                label = "На час",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PublicStatDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = 14.dp)
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.extended.cardBorder)
    )
}

@Composable
private fun PublicStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.sm))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 12.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicAboutCard(
    bio: String,
    skills: List<String>,
    phone: String,
    onDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Информация",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            if (bio.isNotBlank()) {
                Text(text = bio, style = MaterialTheme.typography.bodyMedium)
            }
            if (skills.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    skills.forEach { TagChip(text = it) }
                }
            }
            if (phone.isNotBlank()) {
                Surface(
                    onClick = onDial,
                    shape = RoundedCornerShape(Radius.sm),
                    color = MaterialTheme.extended.offerContainer,
                    modifier = Modifier.testTag("public_profile_phone_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/** Two-column portfolio grid + structured portfolio projects for Pro/Business providers. */
@Composable
private fun PortfolioCard(
    description: String,
    images: List<String>,
    projects: List<PortfolioProject> = emptyList(),
    onOpen: (Int) -> Unit,
    onOpenProjectPhoto: (List<String>, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Портфолио",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (images.isNotEmpty()) {
                PortfolioGrid(
                    images = images,
                    onOpen = onOpen,
                    tagPrefix = "public_profile_portfolio_"
                )
            }
            if (projects.isNotEmpty()) {
                HairlineDivider()
                Text(
                    text = "Реализирани проекти (${projects.size})",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() }
                )
                projects.forEach { project ->
                    val allPhotos = (project.beforeImages + project.afterImages + project.galleryImages)
                        .filter { it.isNotBlank() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(project.title, style = MaterialTheme.typography.titleSmall)
                        val meta = listOfNotNull(
                            project.category.takeIf { it.isNotBlank() }?.let { ServiceCategory.fromKey(it).shortName },
                            project.durationLabel.takeIf { it.isNotBlank() },
                            project.priceLabel.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (project.description.isNotBlank()) {
                            Text(
                                text = project.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (allPhotos.isNotEmpty()) {
                            PortfolioGrid(
                                images = allPhotos,
                                onOpen = { idx -> onOpenProjectPhoto(allPhotos, idx) },
                                tagPrefix = "public_project_${project.id}_"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicProfileActionBar(
    allowPhone: Boolean,
    allowChat: Boolean,
    allowBooking: Boolean,
    onCall: () -> Unit,
    onChat: () -> Unit,
    onBookSlot: (() -> Unit)? = null
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Space.screen, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allowPhone) {
                    AppOutlinedButton(
                        text = "Обади се",
                        onClick = onCall,
                        leadingIcon = Icons.Rounded.Call,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("public_profile_call_btn")
                    )
                }
                if (allowBooking && onBookSlot != null) {
                    AppOutlinedButton(
                        text = "Запази час",
                        onClick = onBookSlot,
                        leadingIcon = Icons.Rounded.EventAvailable,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("public_profile_book_btn")
                    )
                }
                if (allowChat) {
                    AppButton(
                        text = "Съобщение",
                        onClick = onChat,
                        leadingIcon = Icons.AutoMirrored.Rounded.Chat,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("public_profile_chat_btn")
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AppPreferences
import com.example.data.remote.ListingStatus
import com.example.data.remote.ProfileReview
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.resolvedListingStatus
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ListingCardSkeleton
import com.example.ui.components.MultiCategorySubcategoryPickerDialog
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.ProfileReviewCard
import com.example.ui.components.ProfileReviewsHeaderCard
import com.example.ui.components.RatingSummaryPill
import com.example.ui.components.SellerAvatar
import com.example.ui.components.ServiceListingCard
import com.example.ui.theme.ProfileAccent
import com.example.ui.theme.ProfileContainer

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
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }
    var previewPhoto by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestedProfileSection) {
        val target = requestedProfileSection
        if (target != null && target in 0..2) {
            selectedSection = target
            onConsumeRequestedProfileSection()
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val myServicesCount = (myServicesState as? UiState.Success)?.data?.size ?: 0
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    border = BorderStroke(1.dp, ProfileAccent.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (profile.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Профилна снимка на ${profile.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                SellerAvatar(
                                    name = profile.displayName,
                                    sizeDp = 60,
                                    accentColor = ProfileAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                val subtitleParts = listOfNotNull(
                                    userRole.displayName,
                                    profile.city.takeIf { it.isNotBlank() },
                                    if (profile.hourlyRateBgn > 0) "${profile.hourlyRateBgn} евро на час" else null
                                )
                                Text(
                                    text = subtitleParts.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (profile.headline.isNotBlank()) {
                                    Text(
                                        text = profile.headline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("profile_edit_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Редактирай профила",
                                    tint = ProfileAccent
                                )
                            }
                        }

                        if (myRatingSummary.reviewCount > 0) {
                            RatingSummaryPill(summary = myRatingSummary)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ProfileContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, ProfileAccent.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProfileStatPill(
                                    value = myServicesCount.toString(),
                                    label = "Обяви",
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatPill(
                                    value = pendingOrdersCount.toString(),
                                    label = "Поръчки",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = onOpenOrders)
                                        .testTag("profile_orders_stat")
                                )
                                ProfileStatPill(
                                    value = favoriteServices.size.toString(),
                                    label = "Любими",
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatPill(
                                    value = messagesCount.toString(),
                                    label = "Чатове",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (profile.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Phone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = profile.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (profile.bio.isNotBlank()) {
                            Text(
                                text = profile.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val pickedLabels = remember(profile.interestedCategories, profile.customServices, profile.skills) {
                            val cats = profile.interestedCategories.mapNotNull { key ->
                                ServiceCategory.entries.firstOrNull { it.name == key }?.displayName
                            }
                            (cats + profile.customServices + profile.skills).distinct().take(24)
                        }
                        if (pickedLabels.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pickedLabels.forEach { label ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (profile.portfolioDescription.isNotBlank() || profile.portfolioImages.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Портфолио",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (profile.portfolioDescription.isNotBlank()) {
                                    Text(
                                        text = profile.portfolioDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (profile.portfolioImages.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(profile.portfolioImages) { idx, encoded ->
                                            Base64Photo(
                                                encoded = encoded,
                                                contentDescription = "Портфолио снимка ${idx + 1}",
                                                modifier = Modifier
                                                    .size(96.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { previewPhoto = encoded }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ProfileContainer,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = ProfileAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Настройки за известия",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = when {
                                            !hasNotificationPermission -> "Нужно е разрешение за известия"
                                            isPushRegistered -> "Известия: Активни"
                                            else -> "Известия: Готови"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!hasNotificationPermission) MaterialTheme.colorScheme.error else ProfileAccent
                                    )
                                }
                            }
                            if (!hasNotificationPermission) {
                                TextButton(
                                    onClick = onRequestNotificationPermission,
                                    modifier = Modifier.testTag("profile_enable_push_btn")
                                ) {
                                    Text("Разреши", color = ProfileAccent, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                TextButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("profile_open_notifications_btn")
                                ) {
                                    Text("Център", color = ProfileAccent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        NotificationPreferenceRow(
                            title = "Съобщения и отговори",
                            checked = appPreferences.notifyMessages,
                            onCheckedChange = onToggleNotifyMessages,
                            tag = "pref_notify_messages"
                        )
                        NotificationPreferenceRow(
                            title = "Нови заявки и статус на поръчки",
                            checked = appPreferences.notifyOrders,
                            onCheckedChange = onToggleNotifyOrders,
                            tag = "pref_notify_orders"
                        )
                        NotificationPreferenceRow(
                            title = "Оценки и отзиви",
                            checked = appPreferences.notifyReviews,
                            onCheckedChange = onToggleNotifyReviews,
                            tag = "pref_notify_reviews"
                        )
                        NotificationPreferenceRow(
                            title = "Системни известия",
                            checked = appPreferences.notifySystem,
                            onCheckedChange = onToggleNotifySystem,
                            tag = "pref_notify_system"
                        )
                    }
                }
            }

            item {
                val myCount = (myServicesState as? UiState.Success)?.data?.size ?: 0
                val tabItems = listOf(
                    Triple(0, if (myCount > 0) "Обяви ($myCount)" else "Обяви", "profile_my_services_tab"),
                    Triple(1, if (favoriteServices.isNotEmpty()) "Любими (${favoriteServices.size})" else "Любими", "profile_favorites_tab"),
                    Triple(2, if (profileReviews.isNotEmpty()) "Отзиви (${profileReviews.size})" else "Отзиви", "profile_reviews_tab")
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isNarrow = maxWidth < 330.dp
                    Surface(
                        shape = RoundedCornerShape(999.dp),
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
                            tabItems.forEach { (idx, label, tag) ->
                                val isSelected = selectedSection == idx
                                val bgColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else Color.Transparent,
                                    animationSpec = tween(120),
                                    label = "profile_tab_bg_$idx"
                                )
                                val fgColor by animateColorAsState(
                                    targetValue = if (isSelected) ProfileAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(120),
                                    label = "profile_tab_fg_$idx"
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = bgColor,
                                    border = if (isSelected) BorderStroke(1.dp, ProfileAccent.copy(alpha = 0.25f)) else null,
                                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = { selectedSection = idx })
                                        .testTag(tag)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = if (isNarrow) 10.5.sp else 12.sp
                                            ),
                                            color = fgColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedSection == 0) {
                when (myServicesState) {
                    is UiState.Loading -> {
                        items(2) {
                            ListingCardSkeleton()
                        }
                    }
                    is UiState.Error -> {
                        item { ErrorStateCard(message = myServicesState.message) }
                    }
                    is UiState.Success -> {
                        if (myServicesState.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.WorkOutline,
                                    title = "Нямате публикувани обяви",
                                    subtitle = "Публикувайте първата си услуга или заявка.",
                                    actionLabel = "Публикувай услуга",
                                    onAction = onNavigateToCreate
                                )
                            }
                        } else {
                            items(myServicesState.data, key = { it.id }) { service ->
                                val currentStatus = service.resolvedListingStatus()
                                ServiceListingCard(
                                    service = service,
                                    isFavorite = service.id in favoriteIds,
                                    isOwnListing = true,
                                    onClick = { onServiceClick(service.id) },
                                    onToggleFavorite = { onToggleFavorite(service.id) },
                                    ownerRating = ownerRatings[service.ownerId],
                                    accentColor = ProfileAccent,
                                    showStatusBadge = true,
                                    ownerFooterSlot = {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ListingStatus.entries.forEach { statusOption ->
                                                    val isPicked = currentStatus == statusOption
                                                    FilterChip(
                                                        selected = isPicked,
                                                        onClick = {
                                                            if (!isPicked) {
                                                                onUpdateServiceStatus(service.id, statusOption)
                                                            }
                                                        },
                                                        label = {
                                                            Text(
                                                                text = statusOption.displayName,
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = ProfileAccent,
                                                            selectedLabelColor = Color.White
                                                        )
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = { deleteCandidateId = service.id },
                                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                                ) {
                                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Изтрий")
                                                }
                                                TextButton(onClick = { onEditService(service.id) }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Редактирай")
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else if (selectedSection == 1) {
                if (favoriteServices.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "Нямате запазени любими обяви",
                            subtitle = "Запазените обяви се появяват тук."
                        )
                    }
                } else {
                    items(favoriteServices, key = { it.id }) { service ->
                        ServiceListingCard(
                            service = service,
                            isFavorite = true,
                            isOwnListing = service.ownerId == currentUserId,
                            onClick = { onServiceClick(service.id) },
                            onToggleFavorite = { onToggleFavorite(service.id) },
                            ownerRating = ownerRatings[service.ownerId],
                            accentColor = ProfileAccent
                        )
                    }
                }
            } else {
                item {
                    ProfileReviewsHeaderCard(
                        summary = myRatingSummary,
                        canWriteReview = false,
                        hasExistingOwnReview = false,
                        onWriteReviewClick = {}
                    )
                }
                if (profileReviews.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.RateReview,
                            title = "Все още нямате отзиви",
                            subtitle = "Оценките от завършени поръчки се появяват тук."
                        )
                    }
                } else {
                    items(profileReviews, key = { it.id }) { review ->
                        ProfileReviewCard(
                            review = review,
                            isOwnReview = false
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showSignOutConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .testTag("profile_signout_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Изход от профила")
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { name, headline, city, bio, skills, rate, phone, role, cats, customSvcs, portfolioDesc, portfolioImgs ->
                showEditDialog = false
                onUpdateProfile(name, headline, city, bio, skills, rate, phone, role, cats, customSvcs, portfolioDesc, portfolioImgs)
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Изход от профила") },
            text = { Text("Искате ли да излезете от вашия Google профил?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Излез")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
                    Text("Отказ")
                }
            }
        )
    }

    val pendingDeleteId = deleteCandidateId
    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text("Изтриване на обява") },
            text = { Text("Сигурни ли сте, че искате да изтриете тази обява?") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidateId = null
                        onDeleteService(pendingDeleteId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Изтрий")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateId = null }) {
                    Text("Отказ")
                }
            }
        )
    }

    val zooming = previewPhoto
    if (zooming != null) {
        PhotoLightboxDialog(encoded = zooming, onDismiss = { previewPhoto = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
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
    var displayName by remember { mutableStateOf(profile.displayName) }
    var headline by remember { mutableStateOf(profile.headline) }
    var city by remember {
        mutableStateOf(
            profile.city.takeIf { it.isNotBlank() && it != ServiceCatalog.ALL_LOCATIONS } ?: "София"
        )
    }
    var bio by remember { mutableStateOf(profile.bio) }
    var customServicesText by remember {
        mutableStateOf((profile.customServices + profile.skills).distinct().joinToString(", "))
    }
    var rateText by remember { mutableStateOf(if (profile.hourlyRateBgn > 0) profile.hourlyRateBgn.toString() else "") }
    var phone by remember { mutableStateOf(profile.phone) }
    var role by remember { mutableStateOf(UserRole.fromKey(profile.role)) }
    val selectedCategories = remember {
        mutableStateListOf<ServiceCategory>().apply {
            profile.interestedCategories.forEach { key ->
                ServiceCategory.entries.firstOrNull { it.name == key }?.let { add(it) }
            }
        }
    }
    var portfolioDescription by remember { mutableStateOf(profile.portfolioDescription) }
    var portfolioImages by remember { mutableStateOf(profile.portfolioImages) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showCityPicker by remember { mutableStateOf(false) }
    var showCatalogPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редакция на профил и портфолио") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 60) displayName = it; errorMsg = null },
                    label = { Text("Име или фирма (минимум 2 символа)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { if (it.length <= 100) headline = it },
                    label = { Text("Професия или специализация") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Роля в приложението", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { candidate ->
                        FilterChip(
                            selected = role == candidate,
                            onClick = { role = candidate },
                            label = { Text(candidate.displayName) }
                        )
                    }
                }
                Text("Населено място", style = MaterialTheme.typography.labelMedium)
                Surface(
                    onClick = { showCityPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(city, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Избери град")
                    }
                }

                Text("Категории и подкатегории", style = MaterialTheme.typography.labelMedium)
                Surface(
                    onClick = { showCatalogPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Избери от пълния каталог (${selectedCategories.size} категории)",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Отвори каталога", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ServiceCategory.entries, key = { it.name }) { cat ->
                        val picked = cat in selectedCategories
                        FilterChip(
                            selected = picked,
                            onClick = {
                                if (picked) selectedCategories.remove(cat)
                                else selectedCategories.add(cat)
                            },
                            label = { Text(cat.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customServicesText,
                    onValueChange = { customServicesText = it },
                    label = { Text("Конкретни дейности и умения, разделени със запетая") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 500) bio = it },
                    label = { Text("За мен и професионален опит") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = portfolioDescription,
                    onValueChange = { if (it.length <= 800) portfolioDescription = it },
                    label = { Text("Описание на портфолиото") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                PhotoPickerSection(
                    images = portfolioImages,
                    onImagesChanged = { portfolioImages = it },
                    title = "Портфолио снимки",
                    subtitle = "До 4 снимки"
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Ставка в евро на час (по желание)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 30) phone = it },
                    label = { Text("Телефон (по желание)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = displayName.trim()
                    if (cleanName.length < 2) {
                        errorMsg = "Името трябва да е поне 2 символа."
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
            ) {
                Text("Запази")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отказ")
            }
        }
    )

    if (showCityPicker) {
        CityPickerDialog(
            selectedCities = setOf(city),
            multiSelect = false,
            includeAllOption = false,
            onConfirm = { picked -> picked.firstOrNull()?.let { city = it } },
            onDismiss = { showCityPicker = false }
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
private fun ProfileStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NotificationPreferenceRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ProfileAccent,
                checkedBorderColor = ProfileAccent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

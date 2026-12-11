package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.ProfileReview
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.UserRole
import com.example.data.remote.effectiveSubscriptionExpiresAt
import com.example.data.remote.hasActiveSubscription
import com.example.ui.UiState
import com.example.ui.components.BULGARIAN_CITIES
import com.example.ui.components.Base64Photo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.PhotoPickerSection
import com.example.ui.components.ProfileReviewCard
import com.example.ui.components.ProfileReviewsHeaderCard
import com.example.ui.components.RatingSummaryPill
import com.example.ui.components.SellerAvatar
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.VibrantGradientButton
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    isBillingBusy: Boolean,
    isPromoBusy: Boolean,
    promoErrorMessage: String?,
    onActivateSubscription: () -> Unit,
    onRefreshSubscription: () -> Unit,
    onManagePlaySubscription: () -> Unit,
    onRedeemPromoCode: (String) -> Unit,
    onClearPromoError: () -> Unit,
    onCheckSubscriptionExpiration: () -> Unit,
    onServiceClick: (String) -> Unit,
    onEditService: (String) -> Unit,
    onDeleteService: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onNavigateToCreate: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        onCheckSubscriptionExpiration()
    }

    var selectedSection by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }
    var previewPhoto by remember { mutableStateOf<String?>(null) }
    var showSubscriptionDialog by remember { mutableStateOf(false) }
    var promoCodeInput by remember { mutableStateOf("") }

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
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                SellerAvatar(name = profile.displayName, sizeDp = 60)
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
                                    if (profile.hourlyRateBgn > 0) "${profile.hourlyRateBgn} €/ч" else null
                                )
                                Text(
                                    text = subtitleParts.joinToString(" · "),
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
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (myRatingSummary.reviewCount > 0) {
                            RatingSummaryPill(summary = myRatingSummary)
                        }

                        // Calm 3-column stats strip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                    value = favoriteServices.size.toString(),
                                    label = "Любими",
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatPill(
                                    value = messagesCount.toString(),
                                    label = "Съобщения",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (profile.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (profile.phoneConfirmed) Icons.Filled.Verified else Icons.Filled.Phone,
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
                                ServiceCategory.entries.firstOrNull { it.name == key }?.shortName
                            }
                            (cats + profile.customServices + profile.skills).distinct().take(8)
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
                val isSubscriptionActive = profile.hasActiveSubscription()
                val effectiveExpiresAt = profile.effectiveSubscriptionExpiresAt()
                val isPromoSubscription = isSubscriptionActive && profile.usedPromoCode.isNotBlank()
                val formattedRenewalDate = remember(effectiveExpiresAt) {
                    if (effectiveExpiresAt > 0L) {
                        SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("bg-BG"))
                            .format(Date(effectiveExpiresAt))
                    } else {
                        null
                    }
                }
                LaunchedEffect(isSubscriptionActive) {
                    if (isSubscriptionActive) {
                        promoCodeInput = ""
                    }
                }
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSubscriptionActive) {
                                    SuccessGreen.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = if (isSubscriptionActive) Color(0xFF047857) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Абонамент (4,99 € / месец)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSubscriptionActive) {
                                    SuccessGreen.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                border = if (isSubscriptionActive) {
                                    BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.35f))
                                } else {
                                    null
                                }
                            ) {
                                Text(
                                    text = if (isSubscriptionActive) "Активен" else "Неактивен",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSubscriptionActive) {
                                        Color(0xFF047857)
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = when {
                                isPromoSubscription && formattedRenewalDate != null ->
                                    "Активен с промокод до $formattedRenewalDate."
                                isPromoSubscription ->
                                    "Активен с промокод."
                                isSubscriptionActive && formattedRenewalDate != null ->
                                    "Абонаментът е активен до $formattedRenewalDate."
                                isSubscriptionActive ->
                                    "Абонаментът ви е активен."
                                else ->
                                    "Активирайте абонамент или пробен период за публикуване и чат."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPromoSubscription) Color(0xFF047857) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isPromoSubscription) FontWeight.Medium else FontWeight.Normal
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isSubscriptionActive) {
                                VibrantGradientButton(
                                    text = "Активирай / Пробен период",
                                    onClick = onActivateSubscription,
                                    enabled = !isBillingBusy && !isPromoBusy,
                                    isLoading = isBillingBusy,
                                    loadingText = "Свързване...",
                                    height = 48.dp,
                                    cornerRadius = 999.dp,
                                    modifier = Modifier
                                        .weight(1.65f)
                                        .testTag("activate_subscription_btn")
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onManagePlaySubscription,
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.65f)
                                        .heightIn(min = 48.dp)
                                        .testTag("manage_play_subscription_btn")
                                ) {
                                    Text(
                                        text = "Управление в Google Play",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showSubscriptionDialog = true },
                                enabled = !isBillingBusy,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .heightIn(min = 48.dp)
                                    .testTag("manage_subscription_btn")
                            ) {
                                Text(
                                    text = "Детайли",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !isSubscriptionActive,
                            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Промокод за безплатен достъп",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                OutlinedTextField(
                                    value = promoCodeInput,
                                    onValueChange = { raw ->
                                        val normalized = raw.uppercase().filterNot(Char::isWhitespace).take(40)
                                        promoCodeInput = normalized
                                        if (promoErrorMessage != null) {
                                            onClearPromoError()
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            text = "Въведете промокод",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    enabled = !isPromoBusy,
                                    isError = promoErrorMessage != null,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (promoCodeInput.isNotBlank() && !isPromoBusy) {
                                                onRedeemPromoCode(promoCodeInput)
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("promo_code_input")
                                )
                                AnimatedVisibility(visible = promoErrorMessage != null) {
                                    Text(
                                        text = promoErrorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.testTag("promo_code_error")
                                    )
                                }
                                Button(
                                    onClick = { onRedeemPromoCode(promoCodeInput) },
                                    enabled = !isPromoBusy && promoCodeInput.isNotBlank(),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("apply_promo_code_btn")
                                ) {
                                    if (isPromoBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Проверка...")
                                    } else {
                                        Text("Приложи")
                                    }
                                }
                            }
                        }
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
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed) 0.96f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "profile_tab_scale_$idx"
                            )
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) Color.White else Color.Transparent,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "profile_tab_bg_$idx"
                            )
                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "profile_tab_fg_$idx"
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = bgColor,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) else null,
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .scale(scale)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = androidx.compose.material3.ripple(),
                                        onClick = { selectedSection = idx }
                                    )
                                    .testTag(tag)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp,
                                            letterSpacing = (-0.15).sp
                                        ),
                                        color = fgColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedSection == 0) {
                when (myServicesState) {
                    is UiState.Loading -> {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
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
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.animateItem()
                                ) {
                                    ServiceListingCard(
                                        service = service,
                                        isFavorite = service.id in favoriteIds,
                                        isOwnListing = true,
                                        onClick = { onServiceClick(service.id) },
                                        onToggleFavorite = { onToggleFavorite(service.id) },
                                        ownerRating = ownerRatings[service.ownerId]
                                    )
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
                            modifier = Modifier.animateItem()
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
                            isOwnReview = false,
                            modifier = Modifier.animateItem()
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
                        .height(50.dp)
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

    if (showSubscriptionDialog) {
        SubscriptionStatusDialog(
            profile = profile,
            isBillingBusy = isBillingBusy,
            onDismiss = { showSubscriptionDialog = false },
            onActivateSubscription = {
                showSubscriptionDialog = false
                onActivateSubscription()
            },
            onRefreshSubscription = {
                showSubscriptionDialog = false
                onRefreshSubscription()
            },
            onManagePlaySubscription = {
                showSubscriptionDialog = false
                onManagePlaySubscription()
            }
        )
    }
}

@Composable
private fun SubscriptionStatusDialog(
    profile: UserProfile,
    isBillingBusy: Boolean,
    onDismiss: () -> Unit,
    onActivateSubscription: () -> Unit,
    onRefreshSubscription: () -> Unit,
    onManagePlaySubscription: () -> Unit
) {
    val isSubscriptionActive = profile.hasActiveSubscription()
    val effectiveExpiresAt = profile.effectiveSubscriptionExpiresAt()
    val isPromoSubscription = isSubscriptionActive && profile.usedPromoCode.isNotBlank()
    val formattedRenewalDate = remember(effectiveExpiresAt) {
        if (effectiveExpiresAt > 0L) {
            SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("bg-BG"))
                .format(Date(effectiveExpiresAt))
        } else {
            null
        }
    }
    val statusText = when {
        isPromoSubscription && formattedRenewalDate != null -> "Активен (Промокод) до $formattedRenewalDate"
        isPromoSubscription -> "Активен (Промокод)"
        isSubscriptionActive && formattedRenewalDate != null -> "Активен за 1 месец (до $formattedRenewalDate)"
        isSubscriptionActive -> "Активен за 1 месец (4,99 € / месец)"
        else -> "Неактивен абонамент"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Абонамент в Google Play") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSubscriptionActive) {
                        SuccessGreen.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSubscriptionActive) Color(0xFF047857) else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = if (isPromoSubscription) {
                                "Достъпът е активиран с промокод."
                            } else {
                                "Месечен абонамент 4,99 € / месец с автоматично подновяване през Google Play."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isSubscriptionActive) {
                Button(
                    onClick = onActivateSubscription,
                    enabled = !isBillingBusy
                ) {
                    Text("Активирай (4,99 € / мес.)")
                }
            } else {
                Button(onClick = onManagePlaySubscription) {
                    Text("Управление в Google Play")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onRefreshSubscription,
                    enabled = !isBillingBusy
                ) {
                    Text("Провери статус")
                }
                TextButton(onClick = onDismiss) {
                    Text("Затвори")
                }
            }
        }
    )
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
    val cities = remember { BULGARIAN_CITIES.filter { it != "Всички градове" } }
    var displayName by remember { mutableStateOf(profile.displayName) }
    var headline by remember { mutableStateOf(profile.headline) }
    var city by remember { mutableStateOf(profile.city.ifBlank { "София" }) }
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
                    label = { Text("Име (мин. 2 символа)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = headline,
                    onValueChange = { if (it.length <= 100) headline = it },
                    label = { Text("Професия / специализация") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Роля", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { candidate ->
                        FilterChip(
                            selected = role == candidate,
                            onClick = { role = candidate },
                            label = { Text(candidate.displayName) }
                        )
                    }
                }
                Text("Град", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(cities, key = { it }) { itemCity ->
                        FilterChip(
                            selected = city == itemCity,
                            onClick = { city = itemCity },
                            label = { Text(itemCity) }
                        )
                    }
                }
                Text("Категории услуги", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ServiceCategory.entries, key = { it.name }) { cat ->
                        val picked = cat in selectedCategories
                        FilterChip(
                            selected = picked,
                            onClick = {
                                if (picked) selectedCategories.remove(cat)
                                else selectedCategories.add(cat)
                            },
                            label = { Text(cat.shortName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customServicesText,
                    onValueChange = { customServicesText = it },
                    label = { Text("Къстъм услуги и умения (със запетая)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 500) bio = it },
                    label = { Text("За мен и опит") },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Ставка (€/ч)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 30) phone = it },
                        label = { Text("Телефон") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }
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
                            .take(12)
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
}

@Composable
private fun ProfileStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp, horizontal = 6.dp),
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

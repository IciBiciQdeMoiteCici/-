package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.ListingType
import com.example.data.remote.Review
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.resolvedCities
import com.example.ui.components.Base64Photo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.RatingSummaryPill
import com.example.ui.components.SellerAvatar
import com.example.ui.components.VibrantGradientButton
import com.example.ui.components.categoryAccentColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.formatDays
import com.example.ui.theme.RatingGold
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceDetailScreen(
    currentUserId: String,
    service: ServiceListing?,
    ownerPublicProfile: UserProfile?,
    ownerRating: UserRatingSummary?,
    reviews: List<Review>,
    isFavorite: Boolean,
    hasActiveSubscription: Boolean = true,
    onRequireSubscription: (String) -> Unit = {},
    isSavingOrder: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditService: (String) -> Unit,
    onDeleteService: (String) -> Unit,
    onOpenOwnerProfile: (String) -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onPlaceOrder: (service: ServiceListing, tierName: String, priceBgn: Int, days: Int, requirements: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showOrderDialog by remember { mutableStateOf(false) }
    var orderRequirements by remember { mutableStateOf("") }
    var orderError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewPhoto by remember { mutableStateOf<String?>(null) }

    val isRequest = service?.let { ListingType.fromKey(it.listingType) == ListingType.REQUEST } == true
    val contactPhone = service?.ownerPhone?.takeIf { it.isNotBlank() }
        ?: ownerPublicProfile?.phone?.takeIf { it.isNotBlank() }
        ?: ""

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (isRequest) "Заявка за услуга" else "Детайли за услугата", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (service != null) {
                        IconButton(
                            onClick = { onToggleFavorite(service.id) },
                            modifier = Modifier.testTag("detail_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isFavorite) "Премахни от любими" else "Запази в любими",
                                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (service != null) {
                val isOwner = service.ownerId == currentUserId

                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp
                ) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isOwner) {
                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_delete_btn")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Изтрий")
                                }
                                VibrantGradientButton(
                                    text = "Редактирай",
                                    onClick = { onEditService(service.id) },
                                    leadingIcon = Icons.Filled.Edit,
                                    height = 48.dp,
                                    cornerRadius = 999.dp,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("detail_edit_btn")
                                )
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        if (!hasActiveSubscription) {
                                            onRequireSubscription(
                                                "Нужен е активен абонамент в профила, за да се обаждате."
                                            )
                                        } else if (contactPhone.isBlank()) {
                                            onShowMessage("Авторът на обявата не е посочил телефонен номер.")
                                        } else if (!dialPhoneNumber(context, contactPhone)) {
                                            onShowMessage("Неуспешно отваряне на телефонния указател.")
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_call_btn")
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Обади се")
                                }
                                VibrantGradientButton(
                                    text = "Съобщение",
                                    onClick = {
                                        if (!hasActiveSubscription) {
                                            onRequireSubscription(
                                                "Нужен е активен абонамент в профила, за да пишете съобщения."
                                            )
                                        } else {
                                            onOpenChat(service.ownerId, service.ownerName, service.title)
                                        }
                                    },
                                    enabled = !isSavingOrder,
                                    isLoading = isSavingOrder,
                                    loadingText = "Изпращане...",
                                    leadingIcon = Icons.AutoMirrored.Filled.Chat,
                                    height = 48.dp,
                                    cornerRadius = 999.dp,
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .testTag("detail_chat_btn")
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (service == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val category = ServiceCategory.fromKey(service.category)
            val categoryLabel = service.customCategory.takeIf { it.isNotBlank() } ?: category.displayName
            val accent = categoryAccentColor(category)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (service.galleryImages.isNotEmpty()) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(service.galleryImages) { idx, encoded ->
                                    Box(
                                        modifier = Modifier
                                            .width(268.dp)
                                            .height(186.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { previewPhoto = encoded }
                                    ) {
                                        Base64Photo(
                                            encoded = encoded,
                                            contentDescription = "Снимка ${idx + 1} към услугата",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Black.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}/${service.galleryImages.size}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isRequest) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    text = if (isRequest) "Търси се услуга" else "Предлага се услуга",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isRequest) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = categoryLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = service.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (reviews.isNotEmpty()) {
                                    val avg = reviews.map { it.rating }.average()
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = RatingGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f (%d %s)", avg, reviews.size, if (reviews.size == 1) "отзив" else "отзива"),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                } else {
                                    Text(
                                        text = "Нова обява · Без отзиви все още",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            onClick = { onOpenOwnerProfile(service.ownerId) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_author_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SellerAvatar(name = service.ownerName, sizeDp = 48, accentColor = accent)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = service.ownerName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (service.ownerTitle.isNotBlank()) {
                                            Text(
                                                text = service.ownerTitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = service.resolvedCities().joinToString(", ").ifBlank { service.ownerCity },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (ownerRating != null && ownerRating.reviewCount > 0) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            RatingSummaryPill(summary = ownerRating)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Профил",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Преглед на профила",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (contactPhone.isNotBlank()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (!hasActiveSubscription && service.ownerId != currentUserId) {
                                                    onRequireSubscription(
                                                        "Нужен е активен абонамент в профила (4,99 € / месец или пробен период), за да виждате номера и да се обаждате."
                                                    )
                                                } else {
                                                    dialPhoneNumber(context, contactPhone)
                                                }
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Phone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (hasActiveSubscription || service.ownerId == currentUserId) {
                                                    contactPhone
                                                } else {
                                                    "Нужен е абонамент"
                                                },
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (hasActiveSubscription || service.ownerId == currentUserId) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (hasActiveSubscription || service.ownerId == currentUserId) "Обади се" else "Активирай",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isRequest) "Описание на задачата" else "Описание на услугата",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = service.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val tags = service.tags.filter { it.isNotBlank() }
                            if (tags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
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
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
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
                                    Text(
                                        text = if (isRequest) "Ориентировъчен бюджет" else "Цена на услугата",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${service.basicPriceBgn} €",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            service.basicDays <= 0 && isRequest -> "Желан срок за изпълнение: По договаряне"
                                            service.basicDays <= 0 -> "Срок за изпълнение: По договаряне"
                                            isRequest -> "Желан срок за изпълнение: ${formatDays(service.basicDays)}"
                                            else -> "Срок за изпълнение: ${formatDays(service.basicDays)}"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (service.ownerId != currentUserId) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!hasActiveSubscription) {
                                                onRequireSubscription(
                                                    "Нужен е активен абонамент в профила, за да изпращате запитвания и оферти."
                                                )
                                            } else {
                                                orderError = null
                                                showOrderDialog = true
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("detail_order_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (isRequest) "Изпрати бърза оферта (${service.basicPriceBgn} €)"
                                            else "Изпрати запитване (${service.basicPriceBgn} €)"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (reviews.isEmpty()) "Отзиви" else "Отзиви (${reviews.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (reviews.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.RateReview,
                                title = "Все още няма отзиви",
                                subtitle = "Все още няма оценки за тази обява."
                            )
                        }
                    } else {
                        items(reviews, key = { it.id }) { review ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(review.authorName, style = MaterialTheme.typography.titleSmall)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            repeat(review.rating.coerceIn(1, 5)) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = RatingGold,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (showOrderDialog) {
                AlertDialog(
                    onDismissRequest = { showOrderDialog = false },
                    title = { Text(if (isRequest) "Изпрати оферта" else "Изпрати запитване") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isRequest) {
                                    "Бюджет: ${service.basicPriceBgn} € · Желан срок: ${formatDays(service.basicDays)}"
                                } else {
                                    "Цена: ${service.basicPriceBgn} € · Срок: ${formatDays(service.basicDays)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = orderRequirements,
                                onValueChange = {
                                    if (it.length <= 1000) orderRequirements = it
                                    orderError = null
                                },
                                label = { Text(if (isRequest) "Вашето предложение" else "Какво желаете да бъде изпълнено?") },
                                placeholder = {
                                    Text(
                                        if (isRequest) "Опишете опита си, цената и кога можете да започнете..."
                                        else "Опишете адреса, срока или детайлите на задачата..."
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("order_requirements_input")
                            )
                            if (orderError != null) {
                                Text(
                                    text = orderError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val clean = orderRequirements.trim()
                                if (clean.length < 2) {
                                    orderError = "Въведете поне 2 символа."
                                } else {
                                    showOrderDialog = false
                                    onPlaceOrder(
                                        service,
                                        if (isRequest) "Оферта" else "Запитване",
                                        service.basicPriceBgn,
                                        service.basicDays,
                                        clean
                                    )
                                    orderRequirements = ""
                                }
                            },
                            modifier = Modifier.testTag("confirm_order_btn")
                        ) {
                            Text(if (isRequest) "Изпрати офертата" else "Изпрати запитването")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showOrderDialog = false }) {
                            Text("Отказ")
                        }
                    }
                )
            }

            if (showDeleteConfirm) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirm = false },
                    title = { Text("Изтриване на обява") },
                    text = { Text("Сигурни ли сте, че искате да изтриете тази обява завинаги?") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showDeleteConfirm = false
                                onDeleteService(service.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Изтрий")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirm = false }) {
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
    }
}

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.remote.UserRole
import com.example.ui.components.Base64Photo
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.SellerAvatar
import com.example.ui.components.ServiceListingCard
import com.example.ui.components.VibrantGradientButton
import com.example.ui.components.dialPhoneNumber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublicProfileScreen(
    currentUserId: String,
    targetUserId: String,
    publicProfile: UserProfile?,
    userListings: List<ServiceListing>,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onServiceClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var previewPhoto by remember { mutableStateOf<String?>(null) }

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
    val phoneConfirmed = publicProfile?.phoneConfirmed == true
    val role = publicProfile?.let { UserRole.fromKey(it.role) }
    val isSelf = targetUserId == currentUserId

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Профил", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("public_profile_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        bottomBar = {
            if (!isSelf && targetUserId.isNotBlank()) {
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (phone.isBlank()) {
                                    onShowMessage("Потребителят не е добавил телефонен номер.")
                                } else if (!dialPhoneNumber(context, phone)) {
                                    onShowMessage("Неуспешно отваряне на телефонния указател.")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("public_profile_call_btn")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Обади се")
                        }

                        VibrantGradientButton(
                            text = "Съобщение",
                            onClick = {
                                val title = fallbackListing?.title ?: "Запитване към $displayName"
                                onOpenChat(targetUserId, displayName, title)
                            },
                            leadingIcon = Icons.AutoMirrored.Filled.Chat,
                            height = 48.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("public_profile_chat_btn")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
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
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val photoUrl = publicProfile?.photoUrl.orEmpty()
                                if (photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Профилна снимка на $displayName",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    SellerAvatar(name = displayName, sizeDp = 64)
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    val subParts = listOfNotNull(
                                        role?.displayName,
                                        publicProfile?.hourlyRateBgn?.takeIf { it > 0 }?.let { "$it €/ч" }
                                    )
                                    if (subParts.isNotEmpty()) {
                                        Text(
                                            text = subParts.joinToString(" · "),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (headline.isNotBlank()) {
                                        Text(
                                            text = headline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (city.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = city,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

                                if (phone.isNotBlank()) {
                                    Surface(
                                        onClick = { dialPhoneNumber(context, phone) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (phoneConfirmed) Icons.Filled.Verified else Icons.Filled.Phone,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = phone,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            if (!publicProfile?.bio.isNullOrBlank()) {
                                Text(
                                    text = publicProfile?.bio.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val skillLabels = remember(publicProfile) {
                                val cats = publicProfile?.interestedCategories.orEmpty().mapNotNull { key ->
                                    ServiceCategory.entries.firstOrNull { it.name == key }?.shortName
                                }
                                (cats + publicProfile?.customServices.orEmpty() + publicProfile?.skills.orEmpty())
                                    .distinct()
                                    .take(10)
                            }
                            if (skillLabels.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    skillLabels.forEach { label ->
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

                            val portfolioDesc = publicProfile?.portfolioDescription.orEmpty()
                            val portfolioImages = publicProfile?.portfolioImages.orEmpty()
                            if (portfolioDesc.isNotBlank() || portfolioImages.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Портфолио",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    if (portfolioDesc.isNotBlank()) {
                                        Text(
                                            text = portfolioDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (portfolioImages.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(portfolioImages) { idx, encoded ->
                                                Base64Photo(
                                                    encoded = encoded,
                                                    contentDescription = "Портфолио снимка ${idx + 1}",
                                                    modifier = Modifier
                                                        .size(104.dp)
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
                    Text(
                        text = if (userListings.isEmpty()) "Обяви" else "Обяви (${userListings.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                if (userListings.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.WorkOutline,
                            title = "Няма активни обяви",
                            subtitle = "Този потребител все още няма други активни обяви."
                        )
                    }
                } else {
                    items(userListings, key = { it.id }) { listing ->
                        ServiceListingCard(
                            service = listing,
                            isFavorite = listing.id in favoriteIds,
                            isOwnListing = listing.ownerId == currentUserId,
                            onClick = { onServiceClick(listing.id) },
                            onToggleFavorite = { onToggleFavorite(listing.id) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        val zooming = previewPhoto
        if (zooming != null) {
            PhotoLightboxDialog(encoded = zooming, onDismiss = { previewPhoto = null })
        }
    }
}

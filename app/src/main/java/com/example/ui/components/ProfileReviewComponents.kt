package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ChatThread
import com.example.data.remote.ProfileReview
import com.example.data.remote.UserRatingSummary
import com.example.ui.theme.RatingGold
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RatingSummaryPill(
    summary: UserRatingSummary,
    modifier: Modifier = Modifier
) {
    if (summary.reviewCount <= 0) return
    val reviewWord = if (summary.reviewCount == 1) "отзив" else "отзива"
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = RatingGold.copy(alpha = 0.16f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = RatingGold,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "%.1f (%d %s)",
                    summary.averageRating,
                    summary.reviewCount,
                    reviewWord
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun ProfileReviewCard(
    review: ProfileReview,
    isOwnReview: Boolean,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.forLanguageTag("bg-BG")) }
    val dateLabel = review.updatedAt?.toDate()?.let { dateFormatter.format(it) }
        ?: review.createdAt?.toDate()?.let { dateFormatter.format(it) }
        ?: ""

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    SellerAvatar(name = review.authorName, sizeDp = 32)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOwnReview) "${review.authorName} (Вие)" else review.authorName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (dateLabel.isNotBlank()) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) { idx ->
                        val filled = idx < review.rating.coerceIn(1, 5)
                        Icon(
                            imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (filled) RatingGold else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (isOwnReview && onEditClick != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onEditClick,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Редактирай отзива",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (review.orderContext.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Text(
                        text = "Поръчка: ${review.orderContext}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ProfileReviewDialog(
    targetName: String,
    existingReview: ProfileReview?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, orderContext: String, comment: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var rating by remember(existingReview) { mutableIntStateOf(existingReview?.rating?.coerceIn(1, 5) ?: 5) }
    var orderContext by remember(existingReview) { mutableStateOf(existingReview?.orderContext.orEmpty()) }
    var comment by remember(existingReview) { mutableStateOf(existingReview?.comment.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingReview != null) "Редактирай отзива" else "Отзив за $targetName",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Оценете с от 1 до 5 звезди коректността и изпълнението:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        val selected = star <= rating
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_review_star_$star")
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star от 5 звезди",
                                tint = if (selected) RatingGold else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = orderContext,
                    onValueChange = { if (it.length <= 120) orderContext = it },
                    label = { Text("Изпълнена поръчка / услуга (по избор)") },
                    placeholder = { Text("Напр. Ремонт на баня, коректно плащане...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_review_context_input")
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 600) comment = it
                        errorMsg = null
                    },
                    label = { Text("Кратък отзив (качество и коректност)") },
                    placeholder = { Text("Опишете как мина поръчката и колко коректен е клиентът или изпълнителят...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_review_comment_input")
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (existingReview != null && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Изтрий моя отзив", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = comment.trim()
                    if (clean.length < 2) {
                        errorMsg = "Напишете поне 2 символа за отзива."
                    } else {
                        onSubmit(rating, orderContext.trim(), clean)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("submit_profile_review_btn")
            ) {
                Text(if (existingReview != null) "Запази" else "Публикувай")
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
fun ProfileReviewsHeaderCard(
    summary: UserRatingSummary,
    canWriteReview: Boolean,
    hasExistingOwnReview: Boolean,
    onWriteReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Отзиви и коректност",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                if (summary.reviewCount > 0) {
                    RatingSummaryPill(summary = summary)
                } else {
                    Text(
                        text = "Все още няма оставени отзиви",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (canWriteReview) {
                Button(
                    onClick = onWriteReviewClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("open_profile_review_dialog_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RateReview,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasExistingOwnReview) "Редактирай" else "Остави отзив",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun SubscriptionRequiredDialog(
    message: String,
    onDismiss: () -> Unit,
    onGoToProfile: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Нужен е активен абонамент",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Без активен абонамент или пробен период можете да разглеждате обяви свободно. Активирайте безплатния пробен период или месечния абонамент (4,99 € / месец) от секция „Абонамент“ в профила си.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onGoToProfile,
                modifier = Modifier.testTag("sub_required_go_profile_btn")
            ) {
                Text("Към Профил")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("sub_required_dismiss_btn")
            ) {
                Text("Затвори")
            }
        }
    )
}

@Composable
fun ServiceCompletionBanner(
    currentUserId: String,
    peerId: String,
    peerName: String,
    thread: ChatThread?,
    isBusy: Boolean,
    onMarkCompleted: () -> Unit,
    onConfirmCompletion: () -> Unit,
    onOpenRatingDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val confirmedBy = thread?.completionConfirmedBy.orEmpty()
    val ratedBy = thread?.completionRatedByUids.orEmpty()
    val iConfirmed = currentUserId in confirmedBy
    val peerConfirmed = peerId in confirmedBy
    val bothConfirmed = iConfirmed && peerConfirmed

    val containerColor = when {
        bothConfirmed -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        peerConfirmed && !iConfirmed -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            color = if (bothConfirmed || (peerConfirmed && !iConfirmed)) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                bothConfirmed -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Изпълнението е потвърдено от двете страни",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenRatingDialog,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_completion_rating_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (currentUserId in ratedBy) "Промени рейтинга" else "Дай рейтинг",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        OutlinedButton(
                            onClick = onMarkCompleted,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mark_new_service_completed_btn")
                        ) {
                            Text(
                                text = "Свърших нова услуга",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                peerConfirmed && !iConfirmed -> {
                    Text(
                        text = "$peerName отбеляза, че услугата е свършена. Потвърждавате ли изпълнението?",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = onConfirmCompletion,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_service_completed_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TaskAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Потвърди изпълнението")
                    }
                }

                iConfirmed -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Отбелязахте „Свърших услугата“. Изчаква се потвърждение от $peerName, след което ще можете да дадете рейтинг.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Разбрахте ли се по чат или телефон?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )
                        FilledTonalButton(
                            onClick = onMarkCompleted,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("mark_service_completed_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Свърших услугата",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceCompletionRatingDialog(
    peerName: String,
    defaultServiceTitle: String,
    existingReview: ProfileReview?,
    isSaving: Boolean,
    onSkip: () -> Unit,
    onSubmit: (rating: Int, orderContext: String, comment: String) -> Unit
) {
    var rating by remember(existingReview) {
        mutableIntStateOf(existingReview?.rating?.coerceIn(1, 5) ?: 5)
    }
    var orderContext by remember(existingReview, defaultServiceTitle) {
        mutableStateOf(
            existingReview?.orderContext?.takeIf { it.isNotBlank() } ?: defaultServiceTitle.take(120)
        )
    }
    var comment by remember(existingReview) {
        mutableStateOf(existingReview?.comment.orEmpty())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onSkip,
        icon = {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = RatingGold
            )
        },
        title = {
            Text(
                text = "Желаете ли да дадете рейтинг?",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "И двете страни потвърдиха изпълнението на услугата с $peerName. Изберете от 1 до 5 звезди и добавете кратък коментар:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        val selected = star <= rating
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("completion_rating_star_$star")
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$star от 5 звезди",
                                tint = if (selected) RatingGold else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = orderContext,
                    onValueChange = { if (it.length <= 120) orderContext = it },
                    label = { Text("Изпълнена услуга (по избор)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 600) comment = it
                        errorMsg = null
                    },
                    label = { Text("Кратък коментар") },
                    placeholder = { Text("Опишете качеството на работа или коректността...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_rating_comment_input")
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
                    val clean = comment.trim()
                    if (clean.length < 2) {
                        errorMsg = "Напишете кратък коментар (поне 2 символа)."
                    } else {
                        onSubmit(rating, orderContext.trim(), clean)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("submit_completion_rating_btn")
            ) {
                Text("Изпрати рейтинг")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("skip_completion_rating_btn")
            ) {
                Text("Не сега")
            }
        }
    )
}

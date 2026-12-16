package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ChatThread
import com.example.data.remote.ProfileReview
import com.example.data.remote.UserRatingSummary
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Radius
import com.example.ui.theme.extended
import java.util.Locale

@Composable
fun RatingSummaryPill(
    summary: UserRatingSummary,
    modifier: Modifier = Modifier
) {
    if (summary.reviewCount <= 0) return
    val reviewWord = if (summary.reviewCount == 1) "отзив" else "отзива"
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.pill))
            .background(MaterialTheme.extended.highlightContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = String.format(
                    Locale.US, "Рейтинг %.1f от 5, %d %s", summary.averageRating, summary.reviewCount, reviewWord
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = MaterialTheme.extended.star,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = String.format(Locale.US, "%.1f", summary.averageRating),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.extended.onHighlightContainer
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "(${summary.reviewCount} $reviewWord)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.extended.onHighlightContainer,
            maxLines = 1,
            softWrap = false
        )
    }
}

private val RatingWords = listOf("Много слабо", "Слабо", "Добре", "Много добре", "Отлично")

/**
 * Five 48dp stars that behave as one radio group, with the meaning of the chosen value
 * spelled out underneath. [tagPrefix] keeps the existing per-star test tags.
 */
@Composable
fun StarRatingPicker(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String? = null
) {
    val reduced = LocalReducedMotion.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.Center
        ) {
            (1..5).forEach { star ->
                val filled = star <= rating
                val scale by animateFloatAsState(
                    targetValue = if (filled) 1f else 0.9f,
                    animationSpec = if (reduced) tween(0) else spring(dampingRatio = 0.45f, stiffness = 520f),
                    label = "rating_star_$star"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(
                            selected = star == rating,
                            role = Role.RadioButton,
                            onClick = { onRatingChange(star) }
                        )
                        .semantics { contentDescription = "$star от 5 звезди" }
                        .tagIf(tagPrefix?.let { "$it$star" }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (filled) MaterialTheme.extended.star else MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }
            }
        }
        Text(
            text = RatingWords.getOrElse(rating - 1) { "" },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProfileReviewCard(
    review: ProfileReview,
    isOwnReview: Boolean,
    onEditClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Only a review with words can be reported, because the words are what a moderator judges. */
    onReport: (() -> Unit)? = null
) {
    val date = review.updatedAt?.toDate() ?: review.createdAt?.toDate()

    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(name = review.authorName, size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwnReview) "${review.authorName} (Вие)" else review.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RatingStars(rating = review.rating.coerceIn(1, 5).toDouble(), starSize = 13.dp)
                        if (date != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatRelativeTime(date),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (isOwnReview && onEditClick != null) {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редактирай отзива",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (!isOwnReview && onReport != null && review.comment.isNotBlank()) {
                    ReportReviewButton(author = review.authorName, onClick = onReport)
                }
            }
            if (review.orderContext.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                TagChip(text = "Поръчка: ${review.orderContext}", tone = PillTone.Primary)
            }
            if (review.comment.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = review.comment, style = MaterialTheme.typography.bodyMedium)
            }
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
    var confirmDelete by remember { mutableStateOf(false) }

    // Deleting a review cannot be undone, so it asks once more. The edits above stay as they were
    // if the person steps back.
    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Изтриване на отзива") },
            text = {
                Text(
                    text = "Отзивът ви за $targetName ще бъде премахнат от профила. Това не може да се отмени.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                AppButton(
                    text = "Изтрий отзива",
                    onClick = onDelete,
                    enabled = !isSaving,
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("confirm_delete_profile_review_btn")
                )
            },
            dismissButton = {
                AppTextButton(text = "Назад", onClick = { confirmDelete = false })
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Text(text = if (existingReview != null) "Редактирай отзива" else "Отзив за $targetName")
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StarRatingPicker(
                    rating = rating,
                    onRatingChange = { rating = it },
                    tagPrefix = "profile_review_star_",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderContext,
                    onValueChange = { if (it.length <= 120) orderContext = it },
                    label = { Text("Изпълнена поръчка / услуга (по избор)") },
                    placeholder = { Text("Например: Ремонт на баня, коректно плащане") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.sm),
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
                    placeholder = { Text("Опишете как мина поръчката и колко коректен е клиентът или изпълнителят…") },
                    supportingText = {
                        Text("${comment.length} / 600", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    },
                    isError = errorMsg != null,
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_review_comment_input")
                )
                if (errorMsg != null) {
                    InlineMessage(text = errorMsg.orEmpty())
                }
                if (existingReview != null && onDelete != null) {
                    AppOutlinedButton(
                        text = "Изтрий моя отзив",
                        onClick = { confirmDelete = true },
                        enabled = !isSaving,
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            AppButton(
                text = if (existingReview != null) "Запази" else "Публикувай",
                onClick = {
                    val clean = comment.trim()
                    if (clean.length < 2) {
                        errorMsg = "Напишете поне 2 символа за отзива."
                    } else {
                        onSubmit(rating, orderContext.trim(), clean)
                    }
                },
                enabled = !isSaving,
                loading = isSaving,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("submit_profile_review_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Отказ", onClick = onDismiss)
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
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (summary.reviewCount > 0) {
                Text(
                    text = String.format(Locale.US, "%.1f", summary.averageRating),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Отзиви и коректност",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (summary.reviewCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RatingStars(rating = summary.averageRating, starSize = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (summary.reviewCount == 1) "1 отзив" else "${summary.reviewCount} отзива",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "Все още няма оставени отзиви",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (canWriteReview) {
                Spacer(modifier = Modifier.width(8.dp))
                AppButton(
                    text = if (hasExistingOwnReview) "Редактирай" else "Остави отзив",
                    onClick = onWriteReviewClick,
                    leadingIcon = Icons.Rounded.RateReview,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("open_profile_review_dialog_btn")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    modifier: Modifier = Modifier,
    /** This person blocked the other one, who can then confirm nothing. What they confirmed before still counts. */
    isBlocked: Boolean = false
) {
    val confirmedBy = thread?.completionConfirmedBy.orEmpty()
    val ratedBy = thread?.completionRatedByUids.orEmpty()
    val iConfirmed = currentUserId in confirmedBy
    val peerConfirmed = peerId in confirmedBy
    val bothConfirmed = iConfirmed && peerConfirmed
    if (isBlocked && !peerConfirmed) return

    val ext = MaterialTheme.extended
    val container = when {
        bothConfirmed -> ext.successContainer
        peerConfirmed && !iConfirmed -> ext.requestContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }

    // Docked under the chat's top bar at full width, so it reads as part of the header rather
    // than a card floating over the messages.
    Surface(
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_completion_banner")
    ) {
        Column {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when {
                bothConfirmed -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Изпълнението е потвърдено от двете страни",
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.onSuccessContainer
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppButton(
                            text = if (currentUserId in ratedBy) "Промени рейтинга" else "Дай рейтинг",
                            onClick = onOpenRatingDialog,
                            enabled = !isBusy,
                            leadingIcon = Icons.Rounded.Star,
                            tone = ButtonTone.Highlight,
                            height = ControlHeight.medium,
                            modifier = Modifier.testTag("open_completion_rating_btn")
                        )
                        if (!isBlocked) {
                            AppOutlinedButton(
                                text = "Свърших нова услуга",
                                onClick = onMarkCompleted,
                                enabled = !isBusy,
                                height = ControlHeight.medium,
                                modifier = Modifier.testTag("mark_new_service_completed_btn")
                            )
                        }
                    }
                }

                peerConfirmed && !iConfirmed -> {
                    Text(
                        text = "$peerName отбеляза, че услугата е свършена. Потвърждавате ли изпълнението?",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = ext.onRequestContainer
                    )
                    AppButton(
                        text = "Потвърди изпълнението",
                        onClick = onConfirmCompletion,
                        enabled = !isBusy,
                        loading = isBusy,
                        leadingIcon = Icons.Rounded.TaskAlt,
                        tone = ButtonTone.Secondary,
                        height = ControlHeight.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_service_completed_btn")
                    )
                }

                iConfirmed -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Отбелязахте „Свърших услугата“. Изчаква се потвърждение от $peerName, след което ще можете да дадете рейтинг.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    RowWithButton(
                        button = {
                            AppOutlinedButton(
                                text = "Свърших услугата",
                                onClick = onMarkCompleted,
                                enabled = !isBusy,
                                leadingIcon = Icons.Rounded.CheckCircleOutline,
                                height = ControlHeight.medium,
                                modifier = Modifier.testTag("mark_service_completed_btn")
                            )
                        }
                    ) {
                        Text(
                            text = "Разбрахте ли се по чат или телефон?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        HairlineDivider()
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = MaterialTheme.extended.star
            )
        },
        title = { Text(text = "Желаете ли да дадете рейтинг?") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "И двете страни потвърдиха изпълнението на услугата с $peerName. Изберете от 1 до 5 звезди и добавете кратък коментар:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StarRatingPicker(
                    rating = rating,
                    onRatingChange = { rating = it },
                    tagPrefix = "completion_rating_star_",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderContext,
                    onValueChange = { if (it.length <= 120) orderContext = it },
                    label = { Text("Изпълнена услуга (по избор)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 600) comment = it
                        errorMsg = null
                    },
                    label = { Text("Кратък коментар") },
                    placeholder = { Text("Опишете качеството на работа или коректността…") },
                    isError = errorMsg != null,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_rating_comment_input")
                )
                if (errorMsg != null) {
                    InlineMessage(text = errorMsg.orEmpty())
                }
            }
        },
        confirmButton = {
            AppButton(
                text = "Изпрати рейтинг",
                onClick = {
                    val clean = comment.trim()
                    if (clean.length < 2) {
                        errorMsg = "Напишете кратък коментар (поне 2 символа)."
                    } else {
                        onSubmit(rating, orderContext.trim(), clean)
                    }
                },
                enabled = !isSaving,
                loading = isSaving,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("submit_completion_rating_btn")
            )
        },
        dismissButton = {
            AppTextButton(
                text = "Не сега",
                onClick = onSkip,
                modifier = Modifier.testTag("skip_completion_rating_btn")
            )
        }
    )
}

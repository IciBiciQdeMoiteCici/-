package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppNotification
import com.example.data.remote.NotificationType
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.formatDaysFull
import com.example.data.safety.DeletedPerson
import com.example.ui.UiState
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.CompactListItemSkeleton
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.StarRatingPicker
import com.example.ui.components.StatusPill
import com.example.ui.components.PillTone
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatDayHeader
import com.example.ui.components.formatEuro
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.isSameDay
import com.example.ui.components.pillColors
import com.example.ui.theme.IconSize
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import java.util.Date

private enum class OrderFilterTab(val label: String) {
    ALL("Всички"),
    INCOMING("Входящи"),
    OUTGOING("Изходящи"),
    ACTIVE("Активни"),
    COMPLETED("Завършени")
}

private fun Order.matches(tab: OrderFilterTab, currentUserId: String): Boolean {
    val st = OrderStatus.fromKey(status)
    return when (tab) {
        OrderFilterTab.ALL -> true
        OrderFilterTab.INCOMING -> sellerId == currentUserId
        OrderFilterTab.OUTGOING -> buyerId == currentUserId
        OrderFilterTab.ACTIVE -> st == OrderStatus.PENDING || st == OrderStatus.IN_PROGRESS || st == OrderStatus.DELIVERED
        OrderFilterTab.COMPLETED -> st == OrderStatus.COMPLETED
    }
}

fun orderStatusIcon(status: OrderStatus): ImageVector = when (status) {
    OrderStatus.PENDING -> Icons.Rounded.HourglassTop
    OrderStatus.IN_PROGRESS -> Icons.Rounded.PlayArrow
    OrderStatus.DELIVERED -> Icons.Rounded.Inventory2
    OrderStatus.COMPLETED -> Icons.Rounded.TaskAlt
    OrderStatus.CANCELLED -> Icons.Rounded.Cancel
}

@Composable
fun OrdersScreen(
    currentUserId: String,
    ordersState: UiState<List<Order>>,
    onBack: () -> Unit,
    onUpdateOrderStatus: (orderId: String, nextStatus: OrderStatus) -> Unit,
    onSubmitReview: (orderId: String, serviceId: String, rating: Int, comment: String) -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onOpenService: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by rememberSaveable { mutableStateOf(OrderFilterTab.ALL) }
    var reviewTargetOrder by remember { mutableStateOf<Order?>(null) }
    var cancelTarget by remember { mutableStateOf<Order?>(null) }
    val reduced = LocalReducedMotion.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = "Поръчки и заявки", onBack = onBack, backTag = "orders_back_btn")
        HairlineDivider()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.screen, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(OrderFilterTab.entries, key = { it.name }) { tab ->
                        val count = if (ordersState is UiState.Success) allOrders.count { it.matches(tab, currentUserId) } else 0
                        AppFilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = if (count > 0 && tab != OrderFilterTab.ALL) "${tab.label} ($count)" else tab.label,
                            modifier = Modifier.testTag("orders_filter_${tab.name}")
                        )
                    }
                }

                when (ordersState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(3) { CompactListItemSkeleton() }
                        }
                    }

                    is UiState.Error -> {
                        ErrorStateCard(
                            message = ordersState.message,
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 8.dp)
                        )
                    }

                    is UiState.Success -> {
                        val filtered = remember(ordersState.data, selectedTab, currentUserId) {
                            ordersState.data.filter { it.matches(selectedTab, currentUserId) }
                        }
                        if (filtered.isEmpty()) {
                            EmptyState(
                                title = "Няма поръчки в тази секция",
                                subtitle = "Когато изпратите или получите поръчка/оферта, тя ще се появи тук с пълно проследяване.",
                                art = { SceneIllustration(SceneArt.Orders, it) },
                                modifier = Modifier.padding(top = 24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.testTag("orders_list"),
                                contentPadding = PaddingValues(start = Space.screen, end = Space.screen, top = 4.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { order ->
                                    OrderItemCard(
                                        order = order,
                                        currentUserId = currentUserId,
                                        onUpdateStatus = { next ->
                                            if (next == OrderStatus.CANCELLED) {
                                                cancelTarget = order
                                            } else {
                                                onUpdateOrderStatus(order.id, next)
                                            }
                                        },
                                        onOpenReviewDialog = { reviewTargetOrder = order },
                                        onOpenChat = { peerId, peerName ->
                                            onOpenChat(peerId, peerName, order.serviceTitle)
                                        },
                                        onOpenService = { onOpenService(order.serviceId) },
                                        modifier = if (reduced) Modifier else Modifier.animateItem(
                                            fadeInSpec = tween(Motion.STANDARD),
                                            fadeOutSpec = tween(Motion.FAST)
                                        )
                                    )
                                }
                                item(key = "nav_space") {
                                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetOrder = reviewTargetOrder
    if (targetOrder != null) {
        OrderReviewDialog(
            order = targetOrder,
            onDismiss = { reviewTargetOrder = null },
            onSubmit = { rating, comment ->
                reviewTargetOrder = null
                onSubmitReview(targetOrder.id, targetOrder.serviceId, rating, comment)
            }
        )
    }

    val cancelling = cancelTarget
    if (cancelling != null) {
        val isSeller = cancelling.sellerId == currentUserId
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            icon = { Icon(Icons.Rounded.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (isSeller) "Да откажете ли поръчката?" else "Да отмените ли поръчката?") },
            text = {
                Text(
                    text = "„${cancelling.serviceTitle.ifBlank { "Услуга" }}“ ще бъде маркирана като отменена.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                AppButton(
                    text = if (isSeller) "Откажи" else "Отмени",
                    onClick = {
                        cancelTarget = null
                        onUpdateOrderStatus(cancelling.id, OrderStatus.CANCELLED)
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("order_cancel_confirm_btn")
                )
            },
            dismissButton = {
                AppTextButton(text = "Назад", onClick = { cancelTarget = null })
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderItemCard(
    order: Order,
    currentUserId: String,
    onUpdateStatus: (OrderStatus) -> Unit,
    onOpenReviewDialog: () -> Unit,
    onOpenChat: (peerId: String, peerName: String) -> Unit,
    onOpenService: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = OrderStatus.fromKey(order.status)
    val isSeller = order.sellerId == currentUserId
    val isBuyer = order.buyerId == currentUserId
    val peerId = if (isSeller) order.buyerId else order.sellerId
    val peerName = if (isSeller) order.buyerName else order.sellerName
    // With the account went the chat, the listing and everything that could be reviewed.
    val peerHasLeft = peerId == DeletedPerson.ID
    val canOpenListing = order.serviceId.isNotBlank() && (isSeller || !peerHasLeft)

    AppCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = status.displayName,
                    tone = orderStatusTone(status),
                    icon = orderStatusIcon(status)
                )
                Spacer(modifier = Modifier.weight(1f))
                StatusPill(
                    text = if (isSeller) "Входяща" else "Изходяща",
                    tone = PillTone.Neutral,
                    compact = true
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.xs))
                    .clickable(enabled = canOpenListing, onClickLabel = "Отвори обявата", onClick = onOpenService)
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.serviceTitle.ifBlank { "Услуга" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (canOpenListing) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(name = peerName.ifBlank { "Потребител" }, size = 32.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSeller) "Клиент: $peerName" else "Изпълнител: $peerName",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val created = order.createdAt?.toDate()
                    Text(
                        text = buildString {
                            append("Пакет: ${order.packageTier}")
                            if (created != null) append(" · ${formatRelativeTime(created)}")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatEuro(order.priceBgn),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = formatDaysFull(order.deliveryDays),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OrderProgress(status = status)

            if (order.requirements.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(Radius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isSeller) "Изисквания на клиента" else "Вашите изисквания",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = order.requirements,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!peerHasLeft) Spacer(modifier = Modifier.height(14.dp))
            // Status transitions match the ones the order rules allow for each role.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSeller && status == OrderStatus.PENDING) {
                    AppButton(
                        text = "Приеми",
                        onClick = { onUpdateStatus(OrderStatus.IN_PROGRESS) },
                        leadingIcon = Icons.Rounded.Check,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_accept_${order.id}")
                    )
                    AppOutlinedButton(
                        text = "Откажи",
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_cancel_${order.id}")
                    )
                } else if (isBuyer && status == OrderStatus.PENDING) {
                    AppOutlinedButton(
                        text = "Отмени",
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_cancel_${order.id}")
                    )
                } else if (isSeller && status == OrderStatus.IN_PROGRESS) {
                    AppButton(
                        text = "Предай за преглед",
                        onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                        leadingIcon = Icons.Rounded.Inventory2,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_deliver_${order.id}")
                    )
                } else if (isBuyer && status == OrderStatus.DELIVERED) {
                    AppButton(
                        text = "Потвърди завършване",
                        onClick = { onUpdateStatus(OrderStatus.COMPLETED) },
                        leadingIcon = Icons.Rounded.Check,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_complete_${order.id}")
                    )
                } else if (isBuyer && status == OrderStatus.COMPLETED && !order.reviewed && !peerHasLeft) {
                    AppButton(
                        text = "Остави оценка",
                        onClick = onOpenReviewDialog,
                        leadingIcon = Icons.Rounded.Star,
                        tone = ButtonTone.Highlight,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_review_${order.id}")
                    )
                }

                if (peerId.isNotBlank() && !peerHasLeft) {
                    AppOutlinedButton(
                        text = "Чат",
                        onClick = { onOpenChat(peerId, peerName.ifBlank { "Потребител" }) },
                        leadingIcon = Icons.AutoMirrored.Rounded.Chat,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("order_chat_${order.id}")
                    )
                }
            }
        }
    }
}

/**
 * Four-stage tracker: sent, in progress, delivered, completed. Cancelled orders show a
 * single danger line instead of a broken track.
 */
@Composable
private fun OrderProgress(status: OrderStatus) {
    if (status == OrderStatus.CANCELLED) {
        InlineMessage(text = "Поръчката е отменена.", tone = PillTone.Danger, icon = Icons.Rounded.Cancel)
        return
    }
    val stages = listOf(
        OrderStatus.PENDING to "Изпратена",
        OrderStatus.IN_PROGRESS to "В процес",
        OrderStatus.DELIVERED to "Предадена",
        OrderStatus.COMPLETED to "Завършена"
    )
    val currentIndex = stages.indexOfFirst { it.first == status }.coerceAtLeast(0)
    val reduced = LocalReducedMotion.current
    val done = MaterialTheme.colorScheme.primary
    val todo = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Етап ${currentIndex + 1} от ${stages.size}: ${stages[currentIndex].second}"
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            stages.forEachIndexed { index, _ ->
                val reached = index <= currentIndex
                val dotColor by animateColorAsState(
                    targetValue = if (reached) done else todo,
                    animationSpec = tween(if (reduced) 0 else Motion.STANDARD),
                    label = "stage_dot_$index"
                )
                Box(
                    modifier = Modifier
                        .size(if (index == currentIndex) 12.dp else 10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                if (index < stages.lastIndex) {
                    val fill by animateFloatAsState(
                        targetValue = if (index < currentIndex) 1f else 0f,
                        animationSpec = if (reduced) tween(0) else spring(stiffness = 300f),
                        label = "stage_line_$index"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(Radius.pill))
                            .background(todo)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = fill
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .background(done)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row {
            stages.forEachIndexed { index, (_, label) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (index == currentIndex) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (index <= currentIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = when (index) {
                        0 -> TextAlign.Start
                        stages.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


/** Star picker shared by the review dialogs: five 48dp targets that read as one radio group. */
@Composable
private fun OrderReviewDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, comment: String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Оценка за ${order.sellerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = order.serviceTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StarRatingPicker(
                    rating = rating,
                    onRatingChange = { rating = it },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 600) comment = it
                        error = null
                    },
                    label = { Text("Коментар") },
                    placeholder = { Text("Как премина изпълнението?") },
                    supportingText = {
                        Text("${comment.length} / 600", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
                    },
                    isError = error != null,
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(Radius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_review_comment_input")
                )
                if (error != null) {
                    InlineMessage(text = error.orEmpty())
                }
            }
        },
        confirmButton = {
            AppButton(
                text = "Публикувай",
                onClick = {
                    val clean = comment.trim()
                    if (clean.length < 2) {
                        error = "Въведете кратък коментар (поне 2 символа)."
                    } else {
                        onSubmit(rating, clean)
                    }
                },
                height = ControlHeight.medium,
                modifier = Modifier.testTag("order_review_submit_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Отказ", onClick = onDismiss)
        }
    )
}

private data class NotificationStyle(val icon: ImageVector, val tone: PillTone)

private fun notificationStyle(type: NotificationType): NotificationStyle = when (type) {
    NotificationType.ORDER_NEW,
    NotificationType.ORDER_STATUS -> NotificationStyle(Icons.AutoMirrored.Rounded.ReceiptLong, PillTone.Primary)
    NotificationType.MESSAGE -> NotificationStyle(Icons.AutoMirrored.Rounded.Chat, PillTone.Request)
    NotificationType.REVIEW -> NotificationStyle(Icons.Rounded.Star, PillTone.Highlight)
    NotificationType.SYSTEM -> NotificationStyle(Icons.Rounded.NotificationsActive, PillTone.Neutral)
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteNotification: (String) -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val hasUnread = notifications.any { !it.read }
    val reduced = LocalReducedMotion.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(
            title = "Известия",
            onBack = onBack,
            backTag = "notifications_back_btn",
            actions = {
                if (hasUnread) {
                    AppTextButton(
                        text = "Прочети всички",
                        onClick = onMarkAllRead,
                        leadingIcon = Icons.Rounded.DoneAll,
                        modifier = Modifier.testTag("notifications_mark_all_read_btn")
                    )
                }
            }
        )
        HairlineDivider()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                when (notificationsState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(5) { CompactListItemSkeleton() }
                        }
                    }

                    is UiState.Error -> {
                        ErrorStateCard(
                            message = notificationsState.message,
                            modifier = Modifier.padding(horizontal = Space.screen, vertical = 16.dp)
                        )
                    }

                    is UiState.Success -> {
                        if (notificationsState.data.isEmpty()) {
                            EmptyState(
                                title = "Нямате известия",
                                subtitle = "Известията за нови заявки, промяна на статус, съобщения и оценки се появяват тук.",
                                art = { SceneIllustration(SceneArt.Bell, it) },
                                modifier = Modifier.padding(top = 32.dp)
                            )
                        } else {
                            val groups = remember(notificationsState.data) { groupByDay(notificationsState.data) }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("notifications_list"),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                groups.forEach { (label, items) ->
                                    item(key = "header_$label") {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 18.dp, bottom = 6.dp)
                                        )
                                    }
                                    items(items, key = { it.id }) { notif ->
                                        NotificationRow(
                                            notification = notif,
                                            onClick = { onNotificationClick(notif) },
                                            onDelete = { onDeleteNotification(notif.id) },
                                            modifier = if (reduced) Modifier else Modifier.animateItem(
                                                fadeInSpec = tween(Motion.STANDARD),
                                                fadeOutSpec = tween(Motion.FAST)
                                            )
                                        )
                                    }
                                }
                                item(key = "nav_space") {
                                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun groupByDay(items: List<AppNotification>): List<Pair<String, List<AppNotification>>> {
    val now = Date()
    val result = LinkedHashMap<String, MutableList<AppNotification>>()
    items.forEach { notif ->
        val date = notif.createdAt?.toDate()
        val label = when {
            date == null -> "По-рано"
            isSameDay(date, now) -> "Днес"
            else -> formatDayHeader(date, now)
        }
        result.getOrPut(label) { mutableListOf() }.add(notif)
    }
    return result.map { it.key to it.value }
}

@Composable
private fun NotificationRow(
    notification: AppNotification,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = NotificationType.fromKey(notification.type)
    val style = notificationStyle(type)
    val (container, content) = pillColors(style.tone)
    val unread = !notification.read
    val timeLabel = notification.createdAt?.toDate()?.let { formatRelativeTime(it) }.orEmpty()

    Surface(
        onClick = onClick,
        color = if (unread) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (unread) stateDescription = "Непрочетено" }
            .testTag("notification_card_${notification.id}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .heightIn(min = 72.dp)
                    .padding(start = Space.screen, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = style.icon,
                        contentDescription = type.displayLabel,
                        tint = content,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = notification.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (unread) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                    if (notification.body.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = notification.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // A light dismiss mark: the row is about its message, not about deleting it.
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("notification_delete_${notification.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Изтрий известие",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(IconSize.md)
                    )
                }
            }
            HairlineDivider(modifier = Modifier.padding(start = Space.screen + 56.dp))
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.AppNotification
import com.example.data.remote.NotificationType
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.formatDaysFull
import com.example.ui.UiState
import com.example.ui.components.CompactListItemSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.theme.CreateAccent
import com.example.ui.theme.CreateContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.ExploreContainer
import com.example.ui.theme.HomeAccent
import com.example.ui.theme.HomeContainer
import com.example.ui.theme.MessagesAccent
import com.example.ui.theme.MessagesContainer
import com.example.ui.theme.ProfileAccent
import com.example.ui.theme.ProfileContainer
import com.example.ui.theme.RatingGold
import java.text.SimpleDateFormat
import java.util.Locale

private enum class OrderFilterTab(val label: String) {
    ALL("Всички"),
    INCOMING("Входящи"),
    OUTGOING("Изходящи"),
    ACTIVE("Активни"),
    COMPLETED("Завършени")
}

@OptIn(ExperimentalMaterial3Api::class)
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

    var selectedTab by remember { mutableStateOf(OrderFilterTab.ALL) }
    var reviewTargetOrder by remember { mutableStateOf<Order?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Поръчки и заявки",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("orders_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(OrderFilterTab.entries, key = { it.name }) { tab ->
                        val isSelected = selectedTab == tab
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text(tab.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                selectedContainerColor = ExploreAccent,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("orders_filter_${tab.name}")
                        )
                    }
                }

                when (ordersState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(3) {
                                CompactListItemSkeleton()
                            }
                        }
                    }

                    is UiState.Error -> {
                        ErrorStateCard(
                            message = ordersState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    is UiState.Success -> {
                        val filtered = remember(ordersState.data, selectedTab, currentUserId) {
                            ordersState.data.filter { order ->
                                val st = OrderStatus.fromKey(order.status)
                                when (selectedTab) {
                                    OrderFilterTab.ALL -> true
                                    OrderFilterTab.INCOMING -> order.sellerId == currentUserId
                                    OrderFilterTab.OUTGOING -> order.buyerId == currentUserId
                                    OrderFilterTab.ACTIVE -> st == OrderStatus.PENDING || st == OrderStatus.IN_PROGRESS || st == OrderStatus.DELIVERED
                                    OrderFilterTab.COMPLETED -> st == OrderStatus.COMPLETED
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Filled.ReceiptLong,
                                    title = "Няма поръчки в тази секция",
                                    subtitle = "Когато изпратите или получите поръчка/оферта, тя ще се появи тук с пълно проследяване."
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { order ->
                                    OrderItemCard(
                                        order = order,
                                        currentUserId = currentUserId,
                                        onUpdateStatus = { next -> onUpdateOrderStatus(order.id, next) },
                                        onOpenReviewDialog = { reviewTargetOrder = order },
                                        onOpenChat = { peerId, peerName ->
                                            onOpenChat(peerId, peerName, order.serviceTitle)
                                        },
                                        onOpenService = { onOpenService(order.serviceId) }
                                    )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderItemCard(
    order: Order,
    currentUserId: String,
    onUpdateStatus: (OrderStatus) -> Unit,
    onOpenReviewDialog: () -> Unit,
    onOpenChat: (peerId: String, peerName: String) -> Unit,
    onOpenService: () -> Unit
) {
    val status = OrderStatus.fromKey(order.status)
    val isSeller = order.sellerId == currentUserId
    val isBuyer = order.buyerId == currentUserId
    val peerId = if (isSeller) order.buyerId else order.sellerId
    val peerName = if (isSeller) order.buyerName else order.sellerName
    val roleLabel = if (isSeller) "Входяща от клиент: $peerName" else "Към изпълнител: $peerName"

    val (statusFg, statusBg) = when (status) {
        OrderStatus.PENDING -> CreateAccent to CreateContainer
        OrderStatus.IN_PROGRESS -> HomeAccent to HomeContainer
        OrderStatus.DELIVERED -> ExploreAccent to ExploreContainer
        OrderStatus.COMPLETED -> ProfileAccent to ProfileContainer
        OrderStatus.CANCELLED -> ErrorRed to ErrorRed.copy(alpha = 0.12f)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = BorderStroke(1.dp, statusFg.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusBg
                ) {
                    Text(
                        text = status.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${order.priceBgn} евро, ${formatDaysFull(order.deliveryDays)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ExploreAccent
                )
            }

            Text(
                text = order.serviceTitle.ifBlank { "Услуга" },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.clickable(onClick = onOpenService)
            )

            Text(
                text = "$roleLabel, пакет: ${order.packageTier}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (order.requirements.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = order.requirements,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Status transitions strictly aligned with firestore.rules
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSeller && status == OrderStatus.PENDING) {
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.IN_PROGRESS) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HomeAccent),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_accept_${order.id}")
                    ) {
                        Text("Приеми")
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_cancel_${order.id}")
                    ) {
                        Text("Откажи")
                    }
                } else if (isBuyer && status == OrderStatus.PENDING) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_cancel_${order.id}")
                    ) {
                        Text("Отмени")
                    }
                } else if (isSeller && status == OrderStatus.IN_PROGRESS) {
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ExploreAccent),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_deliver_${order.id}")
                    ) {
                        Text("Предай за преглед")
                    }
                } else if (isBuyer && status == OrderStatus.DELIVERED) {
                    Button(
                        onClick = { onUpdateStatus(OrderStatus.COMPLETED) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ProfileAccent),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_complete_${order.id}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Потвърди завършване")
                    }
                } else if (isBuyer && status == OrderStatus.COMPLETED && !order.reviewed) {
                    Button(
                        onClick = onOpenReviewDialog,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CreateAccent),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_review_${order.id}")
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Остави оценка")
                    }
                }

                if (peerId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenChat(peerId, peerName.ifBlank { "Потребител" }) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("order_chat_${order.id}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Чат")
                    }
                }
            }
        }
    }
}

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
        title = { Text("Оценка за ${order.sellerName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = order.serviceTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                contentDescription = "$star звезди",
                                tint = RatingGold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = {
                        if (it.length <= 600) comment = it
                        error = null
                    },
                    label = { Text("Коментар") },
                    placeholder = { Text("Как премина изпълнението?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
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
                        error = "Въведете кратък коментар (поне 2 символа)."
                    } else {
                        onSubmit(rating, clean)
                    }
                }
            ) {
                Text("Публикувай")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отказ") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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

    val timeFormat = remember { SimpleDateFormat("dd.MM, HH:mm", Locale.getDefault()) }
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val hasUnread = notifications.any { !it.read }

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Известия",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    actions = {
                        if (hasUnread) {
                            TextButton(
                                onClick = onMarkAllRead,
                                modifier = Modifier.testTag("notifications_mark_all_read_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = null,
                                    tint = CreateAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Прочети всички", color = CreateAccent)
                            }
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            repeat(4) {
                                CompactListItemSkeleton()
                            }
                        }
                    }

                    is UiState.Error -> {
                        ErrorStateCard(
                            message = notificationsState.message,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    is UiState.Success -> {
                        if (notificationsState.data.isEmpty()) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Filled.NotificationsNone,
                                    title = "Нямате известия",
                                    subtitle = "Известията за нови заявки, промяна на статус, съобщения и оценки се появяват тук."
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(notificationsState.data, key = { it.id }) { notif ->
                                    val type = NotificationType.fromKey(notif.type)
                                    val (accent, container, icon) = when (type) {
                                        NotificationType.ORDER_NEW,
                                        NotificationType.ORDER_STATUS -> Triple(ExploreAccent, ExploreContainer, Icons.Filled.ReceiptLong)
                                        NotificationType.MESSAGE -> Triple(MessagesAccent, MessagesContainer, Icons.AutoMirrored.Filled.Chat)
                                        NotificationType.REVIEW -> Triple(CreateAccent, CreateContainer, Icons.Filled.Star)
                                        NotificationType.SYSTEM -> Triple(HomeAccent, HomeContainer, Icons.Filled.NotificationsActive)
                                    }
                                    val timeLabel = notif.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()

                                    Card(
                                        onClick = { onNotificationClick(notif) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (!notif.read) {
                                                container.copy(alpha = 0.55f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLowest
                                            }
                                        ),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (!notif.read) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("notification_card_${notif.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(container),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = type.displayLabel,
                                                    tint = accent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (!notif.read) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(accent)
                                                        )
                                                    }
                                                    Text(
                                                        text = notif.title,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.SemiBold
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = notif.body,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (timeLabel.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = timeLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = accent
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeleteNotification(notif.id) },
                                                modifier = Modifier.testTag("notification_delete_${notif.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Изтрий известие",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

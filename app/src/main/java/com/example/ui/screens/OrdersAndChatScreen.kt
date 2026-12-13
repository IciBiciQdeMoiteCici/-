package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.ProfileReview
import com.example.ui.UiState
import com.example.ui.components.CompactListItemSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SellerAvatar
import com.example.ui.components.ServiceCompletionBanner
import com.example.ui.components.ServiceCompletionRatingDialog
import com.example.ui.theme.ExploreAccent
import com.example.ui.theme.ExploreContainer
import com.example.ui.theme.MessagesAccent
import com.example.ui.theme.MessagesContainer
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MessagesScreen(
    currentUserId: String,
    threadsState: UiState<List<ChatThread>>,
    pendingOrdersCount: Int = 0,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenChat: (peerId: String, peerName: String, serviceTitle: String) -> Unit,
    onNavigateToOrders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var unreadOnly by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            if (!hasNotificationPermission) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MessagesContainer,
                    border = BorderStroke(1.dp, MessagesAccent.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MessagesAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Включете известията за нови съобщения.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onRequestNotificationPermission,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("enable_notifications_btn")
                        ) {
                            Text("Включи", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Distinct Violet Inbox Bar: Filter + Quick Orders shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !unreadOnly,
                        onClick = { unreadOnly = false },
                        shape = RoundedCornerShape(999.dp),
                        label = { Text("Всички") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MessagesAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = unreadOnly,
                        onClick = { unreadOnly = true },
                        shape = RoundedCornerShape(999.dp),
                        label = { Text("Непрочетени") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            selectedContainerColor = MessagesAccent,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                Surface(
                    onClick = onNavigateToOrders,
                    shape = RoundedCornerShape(999.dp),
                    color = ExploreContainer,
                    border = BorderStroke(1.dp, ExploreAccent.copy(alpha = 0.25f)),
                    modifier = Modifier.testTag("messages_shortcut_orders")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = ExploreAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (pendingOrdersCount > 0) "Поръчки ($pendingOrdersCount)" else "Поръчки",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ExploreAccent
                        )
                    }
                }
            }

            when (threadsState) {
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
                        message = threadsState.message,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                is UiState.Success -> {
                    val displayed = remember(threadsState.data, unreadOnly, currentUserId) {
                        if (unreadOnly) threadsState.data.filter { it.isUnreadFor(currentUserId) }
                        else threadsState.data
                    }
                    if (displayed.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Filled.Forum,
                                title = if (unreadOnly) "Нямате непрочетени съобщения" else "Нямате съобщения",
                                subtitle = if (unreadOnly) {
                                    "Всички разговори са прочетени."
                                } else {
                                    "Започнете разговор директно от избрана обява."
                                },
                                actionLabel = if (unreadOnly) "Покажи всички" else null,
                                onAction = if (unreadOnly) { { unreadOnly = false } } else null
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(displayed, key = { it.id }) { thread ->
                                val peerId = thread.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                                val peerName = thread.participantNames[peerId] ?: "Потребител"
                                val isUnread = thread.isUnreadFor(currentUserId)
                                val timeText = (thread.updatedAt ?: thread.createdAt)?.toDate()
                                    ?.let { timeFormat.format(it) }
                                    .orEmpty()

                                Card(
                                    onClick = { onOpenChat(peerId, peerName, thread.serviceTitle) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isUnread) {
                                            MessagesContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLowest
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isUnread) {
                                            MessagesAccent.copy(alpha = 0.38f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("thread_card_${thread.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box {
                                            SellerAvatar(
                                                name = peerName,
                                                sizeDp = 48,
                                                accentColor = MessagesAccent
                                            )
                                            if (isUnread) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(MessagesAccent)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = peerName,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (timeText.isNotBlank()) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = timeText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isUnread) MessagesAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                            Text(
                                                text = thread.serviceTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MessagesAccent
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = thread.lastMessage,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThreadScreen(
    currentUserId: String,
    peerId: String,
    peerName: String,
    serviceTitle: String,
    thread: ChatThread? = null,
    existingOwnReview: ProfileReview? = null,
    messages: List<ChatMessage>,
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onOpenPeerProfile: (String) -> Unit,
    onMarkAsRead: () -> Unit,
    onSendMessage: (String) -> Unit,
    onMarkServiceCompleted: () -> Unit = {},
    onConfirmServiceCompletion: () -> Unit = {},
    onMarkCompletionPromptHandled: () -> Unit = {},
    onSubmitCompletionRating: (rating: Int, orderContext: String, comment: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var messageInput by remember { mutableStateOf("") }
    var showCompletionRatingDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val bothConfirmed = thread != null &&
        currentUserId in thread.completionConfirmedBy &&
        peerId in thread.completionConfirmedBy
    LaunchedEffect(bothConfirmed) {
        if (!bothConfirmed) {
            showCompletionRatingDialog = false
        }
    }
    LaunchedEffect(thread?.id, bothConfirmed, thread?.completionRatedByUids) {
        if (thread != null && bothConfirmed && currentUserId !in thread.completionRatedByUids) {
            showCompletionRatingDialog = true
        }
    }

    LaunchedEffect(peerId, messages.size) {
        onMarkAsRead()
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(peerName)
                        if (serviceTitle.isNotBlank()) {
                            Text(
                                text = serviceTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (peerId.isNotBlank()) {
                        IconButton(
                            onClick = { onOpenPeerProfile(peerId) },
                            modifier = Modifier.testTag("chat_open_profile_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Преглед на профила",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { if (it.length <= 1000) messageInput = it },
                            placeholder = { Text("Напишете съобщение") },
                            singleLine = false,
                            maxLines = 4,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )
                        IconButton(
                            onClick = {
                                val clean = messageInput.trim()
                                if (clean.isNotEmpty()) {
                                    onSendMessage(clean)
                                    messageInput = ""
                                }
                            },
                            enabled = messageInput.isNotBlank(),
                            modifier = Modifier.testTag("chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Изпрати",
                                tint = if (messageInput.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                if (peerId.isNotBlank() && peerId != currentUserId) {
                    ServiceCompletionBanner(
                        currentUserId = currentUserId,
                        peerId = peerId,
                        peerName = peerName,
                        thread = thread,
                        isBusy = isBusy,
                        onMarkCompleted = onMarkServiceCompleted,
                        onConfirmCompletion = onConfirmServiceCompletion,
                        onOpenRatingDialog = { showCompletionRatingDialog = true },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Filled.Forum,
                            title = "Начало на разговора",
                            subtitle = "Напишете първото си съобщение до $peerName."
                        )
                    }
                } else {
                    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            val bubbleShape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isMine) 18.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 18.dp
                            )
                            val timeText = msg.createdAt?.toDate()?.let { timeFormat.format(it) }.orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 320.dp)
                                        .clip(bubbleShape)
                                        .background(
                                            if (isMine) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (timeText.isNotBlank()) {
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.align(Alignment.End)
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

        if (showCompletionRatingDialog && bothConfirmed) {
            ServiceCompletionRatingDialog(
                peerName = peerName,
                defaultServiceTitle = thread?.serviceTitle?.takeIf { it.isNotBlank() } ?: serviceTitle,
                existingReview = existingOwnReview,
                isSaving = isBusy,
                onSkip = {
                    showCompletionRatingDialog = false
                    onMarkCompletionPromptHandled()
                },
                onSubmit = { rating, orderContext, comment ->
                    showCompletionRatingDialog = false
                    onSubmitCompletionRating(rating, orderContext, comment)
                    onMarkCompletionPromptHandled()
                }
            )
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.ProfileReview
import com.example.data.safety.DeletedPerson
import com.example.ui.UiState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppTextButton
import com.example.ui.components.ButtonTone
import com.example.ui.components.ClosedBar
import com.example.ui.components.CompactListItemSkeleton
import com.example.ui.components.CountBadge
import com.example.ui.components.EmptyState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.PersonMenu
import com.example.ui.components.PersonSafety
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.ServiceCompletionBanner
import com.example.ui.components.ServiceCompletionRatingDialog
import com.example.ui.components.TabHeader
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatClock
import com.example.ui.components.flushStart
import com.example.ui.components.formatDayHeader
import com.example.ui.components.formatThreadPreview
import com.example.ui.components.isSameDay
import com.example.ui.components.pressScale
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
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
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val unreadCount = (threadsState as? UiState.Success)?.data?.count { it.isUnreadFor(currentUserId) } ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            TabHeader(
                title = "Съобщения",
                subtitle = when (unreadCount) {
                    0 -> null
                    1 -> "1 непрочетен разговор"
                    else -> "$unreadCount непрочетени разговора"
                },
                actions = {
                    OrdersShortcut(count = pendingOrdersCount, onClick = onNavigateToOrders)
                }
            )

            if (!hasNotificationPermission) {
                AppCard(
                    color = MaterialTheme.extended.requestContainer,
                    border = null,
                    modifier = Modifier.padding(start = Space.screen, end = Space.screen, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Включете известията за нови съобщения.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.extended.onRequestContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AppButton(
                            text = "Включи",
                            onClick = onRequestNotificationPermission,
                            tone = ButtonTone.Secondary,
                            height = ControlHeight.medium,
                            modifier = Modifier.testTag("enable_notifications_btn")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = Space.screen),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppFilterChip(
                    selected = !unreadOnly,
                    onClick = { unreadOnly = false },
                    label = "Всички",
                    modifier = Modifier.testTag("messages_filter_all")
                )
                AppFilterChip(
                    selected = unreadOnly,
                    onClick = { unreadOnly = true },
                    label = if (unreadCount > 0) "Непрочетени ($unreadCount)" else "Непрочетени",
                    modifier = Modifier.testTag("messages_filter_unread")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            when (threadsState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(5) { CompactListItemSkeleton() }
                    }
                }

                is UiState.Error -> {
                    ErrorStateCard(
                        message = threadsState.message,
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = 12.dp)
                    )
                }

                is UiState.Success -> {
                    val displayed = remember(threadsState.data, unreadOnly, currentUserId) {
                        if (unreadOnly) threadsState.data.filter { it.isUnreadFor(currentUserId) }
                        else threadsState.data
                    }
                    if (displayed.isEmpty()) {
                        EmptyState(
                            title = if (unreadOnly) "Нямате непрочетени съобщения" else "Нямате съобщения",
                            subtitle = if (unreadOnly) {
                                "Всички разговори са прочетени."
                            } else {
                                "Започнете разговор директно от избрана обява."
                            },
                            art = { SceneIllustration(SceneArt.Chat, it) },
                            actionLabel = if (unreadOnly) "Покажи всички" else null,
                            onAction = if (unreadOnly) { { unreadOnly = false } } else null,
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("messages_list"),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(displayed, key = { it.id }) { thread ->
                                val peerId = thread.participantUids.firstOrNull { it != currentUserId }.orEmpty()
                                val peerName = thread.participantNames[peerId] ?: "Потребител"
                                ThreadRow(
                                    thread = thread,
                                    peerName = peerName,
                                    isUnread = thread.isUnreadFor(currentUserId),
                                    lastIsMine = thread.lastSenderId == currentUserId,
                                    onClick = { onOpenChat(peerId, peerName, thread.serviceTitle) },
                                    modifier = if (reduced) Modifier else Modifier.animateItem(
                                        fadeInSpec = tween(Motion.STANDARD),
                                        fadeOutSpec = tween(Motion.FAST)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrdersShortcut(count: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.pill),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        modifier = Modifier
            .heightIn(min = ControlHeight.medium)
            .semantics { if (count > 0) stateDescription = "$count чакащи действие" }
            .testTag("messages_shortcut_orders")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = if (count > 0) 8.dp else 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Поръчки",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                CountBadge(count = count)
            }
        }
    }
}

@Composable
private fun ThreadRow(
    thread: ChatThread,
    peerName: String,
    isUnread: Boolean,
    lastIsMine: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeText = (thread.updatedAt ?: thread.createdAt)?.toDate()?.let(::threadTime).orEmpty()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Отвори разговора", onClick = onClick)
                .semantics { if (isUnread) stateDescription = "Непрочетен" }
                .padding(horizontal = Space.screen, vertical = 12.dp)
                .testTag("thread_card_${thread.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                UserAvatar(name = peerName, size = 52.dp)
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(14.dp)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (timeText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isUnread) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (thread.serviceTitle.isNotBlank()) {
                    Text(
                        text = thread.serviceTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatThreadPreview(
                        lastMessage = thread.lastMessage,
                        lastIsMine = lastIsMine,
                        peerName = peerName
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HairlineDivider(modifier = Modifier.padding(start = Space.screen + 66.dp))
    }
}

private val shortDateFormat = SimpleDateFormat("d MMM", Locale.forLanguageTag("bg"))

private fun threadTime(date: Date): String {
    val now = Date()
    if (isSameDay(date, now)) return formatClock(date)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time
    if (isSameDay(date, yesterday)) return "Вчера"
    return shortDateFormat.format(date)
}

private sealed interface ChatEntry {
    val key: String

    data class DayHeader(val label: String, override val key: String) : ChatEntry
    data class Bubble(
        val message: ChatMessage,
        val isMine: Boolean,
        val firstInGroup: Boolean,
        val lastInGroup: Boolean
    ) : ChatEntry {
        override val key: String get() = message.id
    }
}

private fun buildChatEntries(messages: List<ChatMessage>, currentUserId: String): List<ChatEntry> {
    val entries = ArrayList<ChatEntry>(messages.size + 4)
    var lastDay: Date? = null
    messages.forEachIndexed { index, message ->
        val date = message.createdAt?.toDate()
        if (date != null && (lastDay == null || !isSameDay(lastDay, date))) {
            entries += ChatEntry.DayHeader(formatDayHeader(date), "day_${message.id}")
            lastDay = date
        }
        val previous = messages.getOrNull(index - 1)
        val next = messages.getOrNull(index + 1)
        val sameAsPrevious = previous != null && previous.senderId == message.senderId &&
            previous.createdAt?.toDate()?.let { p -> date != null && isSameDay(p, date) } != false
        val sameAsNext = next != null && next.senderId == message.senderId &&
            next.createdAt?.toDate()?.let { n -> date != null && isSameDay(n, date) } != false
        entries += ChatEntry.Bubble(
            message = message,
            isMine = message.senderId == currentUserId,
            firstInGroup = !sameAsPrevious,
            lastInGroup = !sameAsNext
        )
    }
    return entries
}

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
    modifier: Modifier = Modifier,
    /** Reporting and blocking the other person. */
    safety: PersonSafety? = null,
    onReportMessage: (ChatMessage) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    // While this is on, a tap on one of the other person's messages reports it.
    var isPicking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = isPicking) { isPicking = false }
    val hasLeft = safety?.hasLeft == true
    val isBlocked = safety?.isBlocked == true

    var messageInput by rememberSaveable { mutableStateOf("") }
    var showCompletionRatingDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val reduced = LocalReducedMotion.current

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

    val entries = remember(messages, currentUserId) { buildChatEntries(messages, currentUserId) }

    // Messages already on screen when the chat opens appear instantly; later ones animate in.
    var initialIds by remember(peerId) { mutableStateOf<Set<String>?>(null) }
    val animatedIds = remember(peerId) { mutableSetOf<String>() }
    LaunchedEffect(peerId, messages.isNotEmpty()) {
        if (initialIds == null && messages.isNotEmpty()) {
            initialIds = messages.map { it.id }.toSet()
        }
    }

    LaunchedEffect(peerId, messages.size) {
        onMarkAsRead()
        if (entries.isNotEmpty()) {
            if (reduced) listState.scrollToItem(entries.lastIndex) else listState.animateScrollToItem(entries.lastIndex)
        }
    }

    val sendMessage: () -> Unit = {
        val clean = messageInput.trim()
        if (clean.isNotEmpty()) {
            onSendMessage(clean)
            messageInput = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ChatTopBar(
            peerId = peerId,
            peerName = peerName,
            serviceTitle = serviceTitle,
            onBack = onBack,
            onOpenPeerProfile = onOpenPeerProfile,
            safety = safety?.takeIf { !hasLeft },
            onReport = {
                // With nothing written by the other person there is only the profile to report.
                if (messages.any { it.senderId != currentUserId }) isPicking = true else safety?.onReport?.invoke()
            }
        )

        if (peerId.isNotBlank() && peerId != currentUserId && !hasLeft) {
            ServiceCompletionBanner(
                currentUserId = currentUserId,
                peerId = peerId,
                peerName = peerName,
                thread = thread,
                isBusy = isBusy,
                onMarkCompleted = onMarkServiceCompleted,
                onConfirmCompletion = onConfirmServiceCompletion,
                onOpenRatingDialog = { showCompletionRatingDialog = true },
                isBlocked = isBlocked
            )
        }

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
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = if (hasLeft) "Разговорът е изтрит" else "Начало на разговора",
                            subtitle = when {
                                hasLeft -> "Съобщенията се изтриват заедно с акаунта."
                                isBlocked -> "Още няма съобщения."
                                else -> "Напишете първото си съобщение до $peerName."
                            },
                            art = { SceneIllustration(SceneArt.Chat, it) }
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("chat_messages_list"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        items(entries, key = { it.key }, contentType = { it::class }) { entry ->
                            when (entry) {
                                is ChatEntry.DayHeader -> DayChip(entry.label)
                                is ChatEntry.Bubble -> {
                                    val seen = initialIds
                                    val shouldAnimate = !reduced && seen != null &&
                                        entry.message.id !in seen && entry.message.id !in animatedIds
                                    MessageBubble(
                                        entry = entry,
                                        animateIn = shouldAnimate,
                                        onAnimated = { animatedIds += entry.message.id },
                                        isPicking = isPicking,
                                        onPick = {
                                            isPicking = false
                                            onReportMessage(entry.message)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when {
            hasLeft -> ClosedBar(text = DeletedPerson.MESSAGE)
            isPicking -> PickMessageBar(
                onWholeProfile = {
                    isPicking = false
                    safety?.onReport?.invoke()
                },
                onCancel = { isPicking = false }
            )
            isBlocked -> ClosedBar(
                text = "Блокирахте този човек. Отблокирайте го, за да му пишете.",
                actionText = "Отблокирай",
                actionTag = "chat_unblock",
                onAction = { safety.onUnblock() }
            )
            else -> Composer(
                value = messageInput,
                onValueChange = { if (it.length <= 1000) messageInput = it },
                onSend = sendMessage
            )
        }
    }

    if (showCompletionRatingDialog && bothConfirmed) {
        ServiceCompletionRatingDialog(
            peerName = peerName,
            defaultServiceTitle = thread.serviceTitle.takeIf { it.isNotBlank() } ?: serviceTitle,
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

@Composable
private fun ChatTopBar(
    peerId: String,
    peerName: String,
    serviceTitle: String,
    onBack: () -> Unit,
    onOpenPeerProfile: (String) -> Unit,
    safety: PersonSafety?,
    onReport: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .height(64.dp)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(Radius.sm))
                        .clickable(enabled = peerId.isNotBlank(), onClickLabel = "Преглед на профила") {
                            onOpenPeerProfile(peerId)
                        }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(name = peerName, size = 40.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (serviceTitle.isNotBlank()) {
                            Text(
                                text = serviceTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (peerId.isNotBlank()) {
                    IconButton(
                        onClick = { onOpenPeerProfile(peerId) },
                        modifier = Modifier.testTag("chat_open_profile_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOutline,
                            contentDescription = "Преглед на профила",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (safety != null) PersonMenu(name = peerName, safety = safety, onReport = onReport)
            }
            HairlineDivider()
        }
    }
}

@Composable
private fun DayChip(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(RoundedCornerShape(Radius.pill))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MessageBubble(
    entry: ChatEntry.Bubble,
    animateIn: Boolean,
    onAnimated: () -> Unit,
    isPicking: Boolean,
    onPick: () -> Unit
) {
    val isMine = entry.isMine
    val canPick = isPicking && !isMine
    val big = 18.dp
    val small = 6.dp
    // The corner on the sender's side stays tight, so consecutive bubbles read as one group.
    val shape = RoundedCornerShape(
        topStart = if (!isMine && !entry.firstInGroup) small else big,
        topEnd = if (isMine && !entry.firstInGroup) small else big,
        bottomStart = if (isMine) big else small,
        bottomEnd = if (isMine) small else big
    )
    val progress = remember { Animatable(if (animateIn) 0f else 1f) }
    LaunchedEffect(animateIn) {
        if (animateIn) {
            progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 520f))
            onAnimated()
        }
    }
    val timeText = entry.message.createdAt?.toDate()?.let(::formatClock).orEmpty()
    // One's own messages step back while the other person's can be picked.
    val presence by animateFloatAsState(
        targetValue = if (isPicking && isMine) 0.4f else 1f,
        animationSpec = tween(if (LocalReducedMotion.current) 0 else Motion.FAST),
        label = "presence"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (entry.firstInGroup) 8.dp else 2.dp)
            .graphicsLayer {
                val p = progress.value
                alpha = p.coerceIn(0f, 1f) * presence
                translationY = (1f - p) * 16.dp.toPx()
                val scale = 0.94f + 0.06f * p
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(if (isMine) 1f else 0f, 1f)
            },
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(start = if (isMine) 48.dp else 0.dp, end = if (isMine) 0.dp else 48.dp)
                .clip(shape)
                .background(
                    if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
                )
                .then(
                    when {
                        isMine -> Modifier
                        canPick -> Modifier
                            .heightIn(min = 48.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            .clickable(onClickLabel = "Подай сигнал за съобщението", onClick = onPick)
                            .testTag("chat_pick_${entry.message.id}")
                        else -> Modifier.border(1.dp, MaterialTheme.extended.cardBorder, shape)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = entry.message.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (timeText.isNotBlank() && entry.lastInGroup) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

/** In place of the message field while the person picks the message they want to report. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickMessageBar(onWholeProfile: () -> Unit, onCancel: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HairlineDivider()
            Column(modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 14.dp, bottom = 4.dp)) {
                Text(
                    text = "Докоснете съобщението, което е проблемът. Модераторите ще видят само него.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.flushStart()
                ) {
                    AppTextButton(
                        text = "Сигнал за профила",
                        onClick = onWholeProfile,
                        modifier = Modifier.testTag("chat_pick_profile")
                    )
                    AppTextButton(
                        text = "Отказ",
                        onClick = onCancel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("chat_pick_cancel")
                    )
                }
            }
        }
    }
}

@Composable
private fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    val canSend = value.isNotBlank()
    val reduced = LocalReducedMotion.current
    val sendColor by animateColorAsState(
        targetValue = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(Motion.FAST),
        label = "send_bg"
    )
    val sendScale by animateFloatAsState(
        targetValue = if (canSend || reduced) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
        label = "send_scale"
    )
    val interaction = remember { MutableInteractionSource() }

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            HairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = { Text("Напишете съобщение…") },
                    maxLines = 5,
                    shape = RoundedCornerShape(Radius.lg),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .graphicsLayer {
                            scaleX = sendScale
                            scaleY = sendScale
                        }
                        .pressScale(interaction, 0.9f)
                        .clip(CircleShape)
                        .background(sendColor)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = Color.White),
                            enabled = canSend,
                            onClickLabel = "Изпрати",
                            onClick = onSend
                        )
                        .testTag("chat_send_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Изпрати",
                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .offset(x = 1.dp)
                    )
                }
            }
        }
    }
}

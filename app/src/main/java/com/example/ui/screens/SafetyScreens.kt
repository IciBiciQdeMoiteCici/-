package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.UserProfile
import com.example.data.safety.BlockedPerson
import com.example.data.safety.LegalLinks
import com.example.ui.DirectoryState
import com.example.ui.TermsState
import com.example.ui.components.AppButton
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BottomActions
import com.example.ui.components.CheckOption
import com.example.ui.components.CompactListItemSkeleton
import com.example.ui.components.EmptyState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InlineMessage
import com.example.ui.components.LegalLinkButtons
import com.example.ui.components.NO_APP_FOR_LINK
import com.example.ui.components.RowWithButton
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.UserAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.openLink
import com.example.ui.components.pages
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space
import kotlinx.coroutines.flow.Flow

/** Reports and blocked people in the Profile tab. */
@Composable
fun SafetyProfileCard(
    blockedCount: Int,
    onOpenReports: () -> Unit,
    onOpenBlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    CardSection(title = "Безопасност", modifier = modifier) {
        LinkRow(
            icon = Icons.Rounded.OutlinedFlag,
            title = "Моите сигнали",
            body = "Какво сте подали и какъв е отговорът",
            onClick = onOpenReports,
            tag = "profile_reports"
        )
        LinkRow(
            icon = Icons.Rounded.Block,
            title = "Блокирани хора",
            body = if (blockedCount == 0) "Няма блокирани" else "Блокирани: $blockedCount",
            onClick = onOpenBlocked,
            tag = "profile_blocked"
        )
    }
}

/** The privacy policy and the terms in the account card. Nothing is shown until they are online. */
@Composable
internal fun LegalLinkRows(links: LegalLinks) {
    val context = LocalContext.current
    var hasFailed by remember { mutableStateOf(false) }
    links.pages().forEach { page ->
        LinkRow(
            icon = Icons.Rounded.Description,
            title = page.title,
            body = null,
            onClick = { hasFailed = !openLink(context, page.link) },
            tag = page.tag,
            trailing = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Отваря се в браузъра",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        )
    }
    if (hasFailed) InlineMessage(text = NO_APP_FOR_LINK, modifier = Modifier.padding(horizontal = Space.md))
}

/* ── Blocked people ── */

@Composable
fun BlockedPeopleScreen(
    state: DirectoryState<List<BlockedPerson>>,
    isBusy: Boolean,
    /** The current public profile. Null while it loads, and when the person has left. */
    observeProfile: (userId: String) -> Flow<UserProfile?>,
    onBack: () -> Unit,
    onOpenUser: (userId: String) -> Unit,
    onUnblock: (userId: String, name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    DirectoryListPage(title = "Блокирани хора", onBack = onBack, modifier = modifier) {
        when (state) {
            DirectoryState.Loading -> items(3, key = { "skeleton_$it" }) { CompactListItemSkeleton(modifier = pageItem) }
            DirectoryState.Unavailable -> item(key = "unavailable") {
                EmptyState(
                    title = "Блокирането още не работи",
                    subtitle = "Опитайте отново по-късно.",
                    art = { SceneIllustration(SceneArt.Error, it) }
                )
            }
            is DirectoryState.Failed -> item(key = "failed") { InlineMessage(text = state.message, modifier = pageItem) }
            is DirectoryState.Ready -> {
                if (state.data.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Няма блокирани хора",
                            subtitle = "Блокирате от менюто с трите точки в чата или в профила на човека.",
                            art = { SceneIllustration(SceneArt.People, it) }
                        )
                    }
                } else {
                    item(key = "meaning") {
                        Text(
                            text = "Те не могат да ви пишат и да ви изпращат поръчки. Не им казваме, че са блокирани.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = 4.dp, bottom = 8.dp)
                        )
                    }
                }
                itemsIndexed(state.data, key = { _, person -> person.userId }) { index, person ->
                    val profile by remember(person.userId) { observeProfile(person.userId) }.collectAsStateWithLifecycle(null)
                    val name = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Потребител"
                    if (index > 0) HairlineDivider(modifier = Modifier.padding(start = Space.screen + 56.dp))
                    BlockedRow(
                        name = name,
                        photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() },
                        since = formatRelativeTime(person.since?.toDate()),
                        isBusy = isBusy,
                        onOpen = { onOpenUser(person.userId) },
                        onUnblock = { onUnblock(person.userId, name) },
                        tag = "blocked_${person.userId}"
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedRow(
    name: String,
    photoUrl: String?,
    since: String,
    isBusy: Boolean,
    onOpen: () -> Unit,
    onUnblock: () -> Unit,
    tag: String
) {
    RowWithButton(
        button = {
            AppOutlinedButton(
                text = "Отблокирай",
                onClick = onUnblock,
                enabled = !isBusy,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("${tag}_unblock")
            )
        },
        modifier = Modifier
            .clickable(onClickLabel = "Отвори профила", onClick = onOpen)
            .padding(horizontal = Space.screen, vertical = 12.dp)
            .testTag(tag)
    ) {
        UserAvatar(name = name, size = 44.dp, photoUrl = photoUrl)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (since.isNotBlank()) {
                Text(
                    text = since.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ── Terms of use ── */

/** Asked once for each version of the terms. Without the tick only the ways out are open. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TermsScreen(
    links: LegalLinks,
    state: TermsState.Asked,
    onAccept: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var accepted by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(top = Space.xl, bottom = Space.md)
        ) {
            Text(
                text = "Правилата на УслугиБГ",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Важат за всички, които публикуват, поръчват, пишат или оставят отзив.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.xs)
            )
            FactCard(
                title = "Какво не е позволено",
                icon = Icons.Rounded.Block,
                tint = MaterialTheme.colorScheme.error,
                facts = listOf(
                    "Измами, неверни обяви и представяне за друг човек или фирма",
                    "Обиди, заплахи, тормоз и омраза",
                    "Незаконни стоки и услуги",
                    "Сексуално съдържание, насилие и всичко, което застрашава дете",
                    "Чужди лични данни и снимки без съгласие",
                    "Спам и неистински отзиви"
                )
            )
            FactCard(
                title = "Ако нещо не е наред",
                icon = Icons.Rounded.OutlinedFlag,
                tint = MaterialTheme.colorScheme.primary,
                facts = listOf(
                    "Натиснете „Подай сигнал“ в обявата, профила, отзива или чата.",
                    "Можете да блокирате човек, който ви притеснява.",
                    "Модераторите скриват обяви и премахват отзиви, които нарушават правилата. При тежко нарушение спираме профила."
                )
            )
            LegalLinkButtons(
                links = links,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.md)
            )
            CheckOption(
                title = "Приемам Общите условия",
                checked = accepted,
                onClick = { if (!state.isBusy) accepted = !accepted },
                modifier = Modifier
                    .padding(top = Space.sm)
                    .testTag("terms_accept")
            )
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.sm)
            ) {
                AppTextButton(
                    text = "Изход",
                    onClick = onSignOut,
                    enabled = !state.isBusy,
                    modifier = Modifier.testTag("terms_signout")
                )
                AppTextButton(
                    text = "Изтриване на акаунта",
                    onClick = onDeleteAccount,
                    enabled = !state.isBusy,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("terms_delete_account")
                )
            }
        }
        if (state.problem != null) {
            Box(modifier = Modifier.widthIn(max = 720.dp)) {
                InlineMessage(
                    text = state.problem,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = 8.dp)
                )
            }
        }
        BottomActions {
            AppButton(
                text = "Продължи",
                onClick = onAccept,
                enabled = accepted,
                loading = state.isBusy,
                loadingText = "Записване…",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terms_continue")
            )
        }
    }
}

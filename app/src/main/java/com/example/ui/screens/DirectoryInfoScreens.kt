package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.directory.ClaimRequest
import com.example.data.directory.CorrectableField
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRank
import com.example.data.directory.DirectoryRanking
import com.example.data.directory.DirectoryRequest
import com.example.data.directory.RequestStatus
import com.example.data.directory.RequestType
import com.example.data.directory.SourceRegistry
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.DirectoryBadgePill
import com.example.ui.components.RankMedal
import com.example.ui.components.EmptyState
import com.example.ui.components.PillTone
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.countLabel
import com.example.ui.components.flushStart
import com.example.ui.components.formatEpochDay
import com.example.ui.components.openLink
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space
import java.util.Locale

/** A directory page that is a list: a back arrow, a title and the content, at a readable width. */
@Composable
internal fun DirectoryListPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = title, onBack = onBack, backTag = "directory_page_back")
        header?.invoke()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("directory_page_list"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                content()
                item(key = "nav_spacer") {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    }
}

private val page = Modifier
    .fillMaxWidth()
    .padding(start = Space.screen, end = Space.screen, top = 12.dp)

private fun number(value: Double): String = String.format(Locale.forLanguageTag("bg-BG"), "%.1f", value)

/** What the directory is, what each mark means, how the top three are chosen and where the data is from. */
@Composable
fun DirectoryAboutScreen(
    onBack: () -> Unit,
    onOpenMyRequests: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val source = remember { SourceRegistry.byId(SourceRegistry.OVERTURE_PLACES) }
    DirectoryListPage(title = "За фирмения каталог", onBack = onBack, modifier = modifier) {
        item(key = "what") {
            InfoCard(title = "Какво виждате") {
                Body("Каталогът събира публични данни за фирми, за да ги намирате по-лесно. Публичният запис не е потребителски профил: фирмата може да не знае за УслугиБГ и няма обяви, поръчки и отзиви тук.")
                Body("Когато собственикът заяви профила и го проверим, записът става „Профил на фирмата“.")
            }
        }
        item(key = "badges") {
            InfoCard(title = "Какво означават знаците") {
                DirectoryBadge.entries.forEach { badge ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DirectoryBadgePill(badge, compact = false)
                        Body(badge.meaning)
                    }
                }
                Body("Знаците не се заменят един с друг, не се купуват и не са гаранция за качеството на работата. Никой не може да си ги даде сам.")
            }
        }
        item(key = "ranking") {
            InfoCard(title = "Как избираме първите три") {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    (1..DirectoryRanking.TOP).forEach { RankMedal(DirectoryRank(it, "място в подреждането"), size = 40.dp) }
                }
                Bullet("Сравняваме фирмите от една услуга в едно населено място. Участват само потвърдени фирми със собствено описание и контакт.")
                Bullet(
                    "Нужни са поне ${DirectoryRanking.FEATURED_MIN_REVIEWS} отзива от клиенти в УслугиБГ, средна оценка от " +
                        "${number(DirectoryRanking.FEATURED_MIN_AVERAGE)} нагоре и отзив от последната година."
                )
                Bullet(
                    "Подреждаме по средна оценка. Към всяка прибавяме ${DirectoryRanking.PRIOR_REVIEWS} отзива по " +
                        "${number(DirectoryRanking.PRIOR_AVERAGE)}, за да не изпревари един отличен отзив много добри."
                )
                Bullet("Отзив за фирма може да остави само клиент, с когото двете страни са потвърдили в чата, че работата е приключена. Така броят на отзивите показва и приключените поръчки.")
                Bullet("Малко предимство дават скорошните отзиви и попълненият профил.")
                Bullet("Подреждането се смята наново при всяко показване. Ако условията изпълняват по-малко от три фирми, показваме по-малко.")
                Bullet("Мястото не се купува. Отзиви от други сайтове не участват.")
            }
        }
        item(key = "sources") {
            InfoCard(title = "Откъде са данните") {
                Body(source?.attribution.orEmpty())
                Body("Вземаме само име, услуга, населено място, сайт и стационарен телефон на дружества. Не публикуваме данни на физически лица, мобилни телефони от източници, имейли, снимки и чужди отзиви.")
                Body("Всеки запис минава през проверки по правила, преди да го покажем. Фирмите не са участвали в тях.")
                Column {
                    source?.documents?.forEach { link ->
                        AppTextButton(
                            text = if ("cdla" in link) "Лиценз CDLA-Permissive-2.0" else "Източници на Overture Maps",
                            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = {
                                if (!openLink(context, link)) onShowMessage("Няма приложение, което да отвори връзката.")
                            },
                            modifier = Modifier.flushStart()
                        )
                    }
                }
            }
        }
        item(key = "rights") {
            InfoCard(title = "Вашите права") {
                Bullet("Управлявате фирмата: заявете профила от страницата ѝ или поискайте да бъде премахната.")
                Bullet("Данните се отнасят до вас: поискайте корекция, възразете срещу показването им или поискайте премахване.")
                Bullet("Докато проверяваме, модератор може да скрие записа. Премахната фирма не се внася отново.")
                Body("Заявките ви се виждат само от вас и от модераторите. Можете да ги изтриете от „Моите заявки“.")
                AppOutlinedButton(
                    text = "Моите заявки",
                    onClick = onOpenMyRequests,
                    height = ControlHeight.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_my_requests")
                )
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    AppCard(modifier = page) {
        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}

@Composable
internal fun Body(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Bullet(text: String) {
    Row {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Body(text)
    }
}

/** The directory in the Profile tab: the person's own requests and, for moderators, the queue. */
@Composable
fun DirectoryProfileCard(
    ownRequests: Int,
    /** Null for everyone who is not a moderator. */
    waiting: Int?,
    onOpenMyRequests: () -> Unit,
    onOpenModeration: () -> Unit,
    onFindBusiness: () -> Unit,
    modifier: Modifier = Modifier
) {
    CardSection(title = "Фирмен каталог", modifier = modifier) {
        LinkRow(
            icon = Icons.Rounded.Storefront,
            title = "Имате фирма?",
            body = "Намерете я в каталога и заявете профила ѝ",
            onClick = onFindBusiness,
            tag = "profile_directory_find"
        )
        LinkRow(
            icon = Icons.Rounded.AssignmentInd,
            title = "Моите заявки",
            body = if (ownRequests == 0) "Заявени профили, корекции и сигнали" else "Изпратени: $ownRequests",
            onClick = onOpenMyRequests,
            tag = "profile_directory_mine"
        )
        if (waiting != null) {
            LinkRow(
                icon = Icons.Rounded.FactCheck,
                title = "Модерация",
                body = if (waiting == 0) "Няма чакащи" else countLabel(waiting, "чака решение", "чакат решение"),
                onClick = onOpenModeration,
                tag = "profile_directory_moderation"
            )
        }
    }
}

/* ── The person's own claims and requests ── */

@Composable
fun MyDirectoryRequestsScreen(
    claims: List<ClaimRequest>,
    requests: List<DirectoryRequest>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenBusiness: (String) -> Unit,
    onWithdrawClaim: (ClaimRequest) -> Unit,
    onWithdrawRequest: (DirectoryRequest) -> Unit,
    onFindBusiness: () -> Unit,
    modifier: Modifier = Modifier
) {
    var deleting by remember { mutableStateOf<(() -> Unit)?>(null) }
    val (owned, openClaims) = claims.partition { it.status == RequestStatus.APPROVED }
    DirectoryListPage(title = "Моите заявки", onBack = onBack, modifier = modifier) {
        if (claims.isEmpty() && requests.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = "Нямате заявки",
                    subtitle = "Заявете фирмата си или предложете корекция от страницата ѝ в каталога.",
                    art = { SceneIllustration(SceneArt.Listings, it) },
                    actionLabel = "Намери фирма",
                    onAction = onFindBusiness,
                    actionTag = "my_requests_find"
                )
            }
        }
        if (owned.isNotEmpty()) {
            item(key = "owned_header") { SectionHeader(title = "Моите фирми", modifier = page) }
            items(owned, key = { "owned_${it.id}" }) { claim ->
                RequestCard(
                    title = claim.entryName,
                    kind = "Управлявате този профил",
                    statusText = "Потвърдена",
                    tone = toneOf(claim.status),
                    onOpen = { onOpenBusiness(claim.entryId) },
                    openText = "Отвори профила"
                )
            }
        }
        if (openClaims.isNotEmpty() || requests.isNotEmpty()) {
            item(key = "requests_header") { SectionHeader(title = "Заявки", modifier = page) }
        }
        items(openClaims, key = { "claim_${it.id}" }) { claim ->
            RequestCard(
                title = claim.entryName,
                kind = "Заявяване на профил · ${formatEpochDay(claim.submittedOnDay)}",
                statusText = claim.status.label,
                tone = toneOf(claim.status),
                note = claim.decisionNote,
                onOpen = { onOpenBusiness(claim.entryId) },
                onDelete = { deleting = { onWithdrawClaim(claim) } },
                isBusy = isBusy
            ) {
                if (claim.status == RequestStatus.PENDING) {
                    Body(claim.method.instruction)
                    CodeCard(claim.code)
                }
            }
        }
        items(requests, key = { "request_${it.id}" }) { request ->
            RequestCard(
                title = request.entryName,
                kind = "${request.type.label} · ${formatEpochDay(request.submittedOnDay)}",
                statusText = request.status.label,
                tone = toneOf(request.status),
                note = request.decisionNote,
                onOpen = { onOpenBusiness(request.entryId) },
                onDelete = { deleting = { onWithdrawRequest(request) } },
                isBusy = isBusy
            ) {
                Body(summaryOf(request))
            }
        }
    }
    deleting?.let { delete ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Изтриване на заявката") },
            text = { Text("Заявката и написаното в нея се изтриват окончателно. Ако още не е решена, модераторите няма да я видят.") },
            confirmButton = {
                AppButton(
                    text = "Изтрий",
                    onClick = {
                        deleting = null
                        delete()
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("my_requests_confirm_delete")
                )
            },
            dismissButton = { AppTextButton(text = "Отказ", onClick = { deleting = null }) }
        )
    }
}

/** What the person asked for, in words: "Услуга: Климатици, Отопление" or "Причина: Подвеждаща информация". */
internal fun summaryOf(request: DirectoryRequest): String {
    val asked = if (request.type == RequestType.CORRECTION) {
        val value = when (request.field) {
            CorrectableField.SERVICE ->
                request.proposedValue.split(',').mapNotNull { DirectoryProfessions.byId(it.trim())?.label }.joinToString(", ")
            else -> request.proposedValue
        }
        "${request.field?.label ?: "Поле"}: ${value.ifBlank { "да се премахне" }}"
    } else {
        "Причина: ${request.reason?.label.orEmpty()}"
    }
    return listOf(asked, request.details).filter { it.isNotBlank() }.joinToString("\n")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RequestCard(
    title: String,
    kind: String,
    statusText: String,
    tone: PillTone,
    onOpen: (() -> Unit)?,
    note: String = "",
    openText: String = "Отвори записа",
    onDelete: (() -> Unit)? = null,
    isBusy: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    AppCard(modifier = page) {
        Column(
            modifier = Modifier.padding(start = Space.md, end = Space.md, top = Space.md, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.Top) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(text = statusText, tone = tone, compact = true)
                }
                Text(text = kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
            if (note.isNotBlank()) Body("Отговор от модератор: $note")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.flushStart()) {
                if (onOpen != null) AppTextButton(text = openText, leadingIcon = Icons.Rounded.AssignmentInd, onClick = onOpen)
                if (onDelete != null) {
                    AppTextButton(
                        text = "Изтрий",
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        onClick = onDelete,
                        enabled = !isBusy,
                        color = MaterialTheme.colorScheme.error,
                        contentDescription = "Изтрий: $title",
                        modifier = Modifier.testTag("request_delete")
                    )
                }
            }
        }
    }
}

internal fun toneOf(status: RequestStatus): PillTone = when (status) {
    RequestStatus.PENDING -> PillTone.Warning
    RequestStatus.APPROVED -> PillTone.Success
    RequestStatus.REJECTED -> PillTone.Danger
}

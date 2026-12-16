package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.directory.ClaimRequest
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryRequest
import com.example.data.directory.RequestType
import com.example.ui.DirectoryState
import com.example.ui.ModerationQueue
import com.example.ui.ReportQueue
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BusinessCardSkeleton
import com.example.ui.components.ButtonTone
import com.example.ui.components.EmptyState
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.flushStart
import com.example.ui.components.formatEpochDay
import com.example.ui.components.placeLine
import com.example.ui.components.servicesLine
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Radius
import com.example.ui.theme.Space

/** What a moderator can decide from the queue. The database checks the role again every time. */
class QueueActions(
    val onApproveClaim: (ClaimRequest) -> Unit,
    val onRejectClaim: (ClaimRequest, reason: String) -> Unit,
    val onApplyCorrection: (DirectoryRequest) -> Unit,
    val onHide: (DirectoryRequest) -> Unit,
    val onErase: (DirectoryRequest) -> Unit,
    val onCloseRequest: (DirectoryRequest) -> Unit,
    val onRejectRequest: (DirectoryRequest, reason: String) -> Unit,
    val onPublish: (entryId: String) -> Unit,
    val onOpenBusiness: (entryId: String) -> Unit,
    val onOpenUser: (userId: String) -> Unit
)

/** A decision that is asked about once more, because other people see its result at once. */
internal class Question(
    val title: String,
    val text: String,
    val button: String,
    val isDangerous: Boolean = false,
    /** Refusals need a reason, and the person who asked will read it. */
    val needsReason: Boolean = false,
    val reasonLabel: String = "Причина",
    /** What the field says before the moderator writes anything. */
    val suggestedReason: String = "",
    val onConfirm: (reason: String) -> Unit
)

private enum class ModerationTab(val tag: String) {
    REPORTS("moderation_tab_reports"),
    CLAIMS("moderation_tab_claims"),
    REQUESTS("moderation_tab_requests"),
    HIDDEN("moderation_tab_hidden")
}

/**
 * Everything that waits for a moderator: reports from all over the app, claims and requests about the
 * directory, and what is hidden now.
 */
@Composable
fun DirectoryModerationScreen(
    state: DirectoryState<ModerationQueue>,
    currentUserId: String,
    isBusy: Boolean,
    actions: QueueActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    reports: DirectoryState<ReportQueue> = DirectoryState.Loading,
    /** Null only where reports are not shown. */
    reportActions: ReportActions? = null
) {
    var tab by rememberSaveable { mutableStateOf(if (reportActions != null) ModerationTab.REPORTS else ModerationTab.CLAIMS) }
    var question by remember { mutableStateOf<Question?>(null) }
    val queue = (state as? DirectoryState.Ready)?.data
    val reported = (reports as? DirectoryState.Ready)?.data
    fun label(of: ModerationTab): String {
        val (name, count) = when (of) {
            ModerationTab.REPORTS -> "Сигнали" to reported?.size
            ModerationTab.CLAIMS -> "Профили" to queue?.claims?.size
            ModerationTab.REQUESTS -> "Заявки" to queue?.requests?.size
            ModerationTab.HIDDEN -> "Скрити" to queue?.let { it.hidden.size + reported?.hidden.orEmpty().size }
        }
        return if (count == null || count == 0) name else "$name ($count)"
    }

    DirectoryListPage(
        title = "Модерация",
        onBack = onBack,
        modifier = modifier,
        header = {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModerationTab.entries.filter { it != ModerationTab.REPORTS || reportActions != null }.forEach { option ->
                    AppFilterChip(
                        selected = tab == option,
                        onClick = { tab = option },
                        label = label(option),
                        modifier = Modifier.testTag(option.tag)
                    )
                }
            }
        }
    ) {
        when (tab) {
            ModerationTab.REPORTS -> if (reportActions != null) {
                whenReady(reports) { openReports(it.reports, currentUserId, isBusy, reportActions) { asked -> question = asked } }
            }
            ModerationTab.CLAIMS -> whenReady(state) { claims(it.claims, currentUserId, isBusy, actions) { asked -> question = asked } }
            ModerationTab.REQUESTS -> whenReady(state) { requests(it.requests, isBusy, actions) { asked -> question = asked } }
            ModerationTab.HIDDEN -> whenReady(state) { records ->
                val listings = reported?.hidden.orEmpty()
                if (listings.isEmpty() && records.hidden.isEmpty()) nothingWaits("Скритите обяви и непрегледаните записи се появяват тук.")
                if (reportActions != null && listings.isNotEmpty()) {
                    item(key = "listings_header") { SectionHeader(title = "Обяви", modifier = pageItem) }
                    hiddenListings(listings, currentUserId, isBusy, reportActions) { asked -> question = asked }
                    if (records.hidden.isNotEmpty()) {
                        item(key = "records_header") { SectionHeader(title = "Фирмен каталог", modifier = pageItem) }
                    }
                }
                hidden(records.hidden, isBusy, actions)
            }
        }
    }
    question?.let { asked -> QuestionDialog(asked, onDismiss = { question = null }) }
}

/** The list itself once it is there, or what to show instead of it. */
private fun <T> LazyListScope.whenReady(state: DirectoryState<T>, content: LazyListScope.(T) -> Unit) {
    when (state) {
        DirectoryState.Loading -> items(3, key = { "skeleton_$it" }) { BusinessCardSkeleton(modifier = pageItem) }
        DirectoryState.Unavailable -> item(key = "refused") {
            EmptyState(
                title = "Нямате достъп",
                subtitle = "Само модераторите на УслугиБГ виждат тази страница.",
                art = { SceneIllustration(SceneArt.Error, it) }
            )
        }
        is DirectoryState.Failed -> item(key = "failed") { InlineMessage(text = state.message, modifier = pageItem) }
        is DirectoryState.Ready -> content(state.data)
    }
}

internal val pageItem = Modifier
    .fillMaxWidth()
    .padding(start = Space.screen, end = Space.screen, top = 12.dp)

internal fun LazyListScope.nothingWaits(subtitle: String) = item(key = "empty") {
    EmptyState(title = "Няма чакащи", subtitle = subtitle, art = { SceneIllustration(SceneArt.Listings, it) })
}

private fun LazyListScope.claims(
    claims: List<ClaimRequest>,
    currentUserId: String,
    isBusy: Boolean,
    actions: QueueActions,
    ask: (Question) -> Unit
) {
    if (claims.isEmpty()) nothingWaits("Новите заявки от собственици се появяват тук.")
    items(claims, key = { it.id }) { claim ->
        val isOwn = claim.userId == currentUserId
        QueueCard(
            title = claim.entryName,
            kind = "Иска да управлява фирмата · ${formatEpochDay(claim.submittedOnDay)}",
            onOpen = { actions.onOpenBusiness(claim.entryId) },
            onOpenUser = { actions.onOpenUser(claim.userId) }
        ) {
            Fact("Роля", claim.role)
            if (claim.note.isNotBlank()) Fact("Бележка", claim.note)
            Fact("Как се проверява", claim.method.check)
            CodeCard(claim.code)
            if (isOwn) {
                InlineMessage(text = "Това е вашата заявка. Друг модератор трябва да я провери.", tone = PillTone.Neutral)
            } else {
                Decisions {
                    AppButton(
                        text = "Потвърди",
                        onClick = {
                            ask(
                                Question(
                                    title = "Потвърждаване на собственик",
                                    text = "Получихте ли код ${claim.code} чрез канала на фирмата, а не от самия заявител?\n\n" +
                                        "Профилът ще получи знак „Потвърден“ и този потребител ще може да променя телефона, сайта и описанието.",
                                    button = "Да, потвърди",
                                    onConfirm = { actions.onApproveClaim(claim) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("claim_approve")
                    )
                    AppOutlinedButton(
                        text = "Откажи",
                        onClick = { ask(refusal(claim.entryName) { reason -> actions.onRejectClaim(claim, reason) }) },
                        enabled = !isBusy,
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("claim_reject")
                    )
                }
            }
        }
    }
}

private fun LazyListScope.requests(
    requests: List<DirectoryRequest>,
    isBusy: Boolean,
    actions: QueueActions,
    ask: (Question) -> Unit
) {
    if (requests.isEmpty()) nothingWaits("Корекциите, възраженията и сигналите се появяват тук.")
    items(requests, key = { it.id }) { request ->
        QueueCard(
            title = request.entryName,
            kind = "${request.type.label} · ${formatEpochDay(request.submittedOnDay)}",
            onOpen = { actions.onOpenBusiness(request.entryId) },
            onOpenUser = { actions.onOpenUser(request.userId) }
        ) {
            Text(text = summaryOf(request), style = MaterialTheme.typography.bodyMedium)
            Decisions {
                if (request.type == RequestType.CORRECTION) {
                    AppButton(
                        text = "Приложи",
                        onClick = {
                            ask(
                                Question(
                                    title = "Прилагане на корекцията",
                                    text = "${summaryOf(request)}\n\nПроверихте ли, че новата информация е вярна? Промяната се вижда веднага.",
                                    button = "Приложи",
                                    onConfirm = { actions.onApplyCorrection(request) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("request_apply")
                    )
                } else {
                    AppButton(
                        text = "Скрий записа",
                        onClick = {
                            ask(
                                Question(
                                    title = "Скриване до проверка",
                                    text = "„${request.entryName}“ изчезва от каталога веднага. Данните и заявката остават, докато решите.",
                                    button = "Скрий",
                                    onConfirm = { actions.onHide(request) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        tone = ButtonTone.Secondary,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("request_hide")
                    )
                    AppOutlinedButton(
                        text = "Изтрий данните",
                        onClick = {
                            ask(
                                Question(
                                    title = "Изтриване на данните",
                                    text = "Данните на „${request.entryName}“ се изтриват окончателно и фирмата не може да бъде внесена повторно. " +
                                        "Това не може да се върне.",
                                    button = "Изтрий",
                                    isDangerous = true,
                                    onConfirm = { actions.onErase(request) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("request_erase")
                    )
                    AppOutlinedButton(
                        text = "Приключи",
                        onClick = {
                            ask(
                                Question(
                                    title = "Приключване без промяна",
                                    text = "Използвайте го, когато проблемът вече е решен. Записът остава, както е сега.",
                                    button = "Приключи",
                                    onConfirm = { actions.onCloseRequest(request) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("request_close")
                    )
                }
                AppOutlinedButton(
                    text = "Откажи",
                    onClick = { ask(refusal(request.entryName) { reason -> actions.onRejectRequest(request, reason) }) },
                    enabled = !isBusy,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("request_reject")
                )
            }
        }
    }
}

private fun LazyListScope.hidden(entries: List<DirectoryEntry>, isBusy: Boolean, actions: QueueActions) {
    items(entries, key = { it.id }) { entry ->
        QueueCard(
            title = entry.name,
            kind = "${servicesLine(entry)} · ${placeLine(entry)}",
            onOpen = { actions.onOpenBusiness(entry.id) }
        ) {
            StatusPill(text = entry.publication.label, tone = PillTone.Warning, compact = true)
            Decisions {
                AppButton(
                    text = "Публикувай",
                    onClick = { actions.onPublish(entry.id) },
                    enabled = !isBusy,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("hidden_publish")
                )
            }
        }
    }
}

private fun refusal(name: String, onConfirm: (String) -> Unit) = Question(
    title = "Отказ на заявката",
    text = "Напишете защо отказвате заявката за „$name“. Подателят ще прочете текста.",
    button = "Откажи заявката",
    isDangerous = true,
    needsReason = true,
    onConfirm = onConfirm
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QueueCard(
    title: String,
    kind: String,
    onOpen: () -> Unit,
    openText: String = "Отвори записа",
    onOpenUser: (() -> Unit)? = null,
    moreLinks: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    AppCard(modifier = pageItem) {
        Column(
            modifier = Modifier.padding(start = Space.md, end = Space.md, top = Space.md, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = kind, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.flushStart()) {
                AppTextButton(text = openText, leadingIcon = Icons.Rounded.FactCheck, onClick = onOpen)
                if (onOpenUser != null) AppTextButton(text = "Профил на подателя", onClick = onOpenUser)
                moreLinks()
            }
        }
    }
}

@Composable
internal fun Fact(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The buttons wrap onto a second line on narrow phones and with large text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Decisions(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
}

@Composable
private fun QuestionDialog(question: Question, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableStateOf(question.suggestedReason) }
    var reasonMissing by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text(question.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(question.text)
                if (question.needsReason) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            if (it.length <= MAX_REASON) reason = it
                            reasonMissing = false
                        },
                        label = { Text(question.reasonLabel) },
                        isError = reasonMissing,
                        supportingText = if (reasonMissing) ({ Text("Полето не може да е празно") }) else null,
                        minLines = 2,
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(Radius.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderation_reason")
                    )
                }
            }
        },
        confirmButton = {
            AppButton(
                text = question.button,
                onClick = {
                    if (question.needsReason && reason.isBlank()) {
                        reasonMissing = true
                    } else {
                        onDismiss()
                        question.onConfirm(reason)
                    }
                },
                tone = if (question.isDangerous) ButtonTone.Danger else ButtonTone.Primary,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("moderation_question_confirm")
            )
        },
        dismissButton = { AppTextButton(text = "Отказ", onClick = onDismiss) }
    )
}

private const val MAX_REASON = 500

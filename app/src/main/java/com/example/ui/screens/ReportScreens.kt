package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.ServiceListing
import com.example.data.safety.ContentReport
import com.example.data.safety.ModerationWorkflow
import com.example.data.safety.ReportReason
import com.example.data.safety.ReportStatus
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.data.safety.ReportWorkflow
import com.example.ui.DirectoryState
import com.example.ui.ReportSubject
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BusinessCardSkeleton
import com.example.ui.components.ButtonTone
import com.example.ui.components.EmptyState
import com.example.ui.components.FormGroup
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.RadioOption
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space

/* ── Sending a report ── */

/** Why something should not be in УслугиБГ. It shows what is reported, so nobody reports the wrong thing. */
@Composable
fun ReportScreen(
    subject: ReportSubject,
    /** There is an earlier report about the same thing that nobody has answered yet. */
    isWaiting: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmit: (reason: ReportReason?, details: String, onResult: (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    onOpenMyReports: () -> Unit = {}
) {
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var details by rememberSaveable { mutableStateOf("") }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    // A report that was just sent arrives in the list before this page has closed.
    var isSending by remember { mutableStateOf(false) }
    if (isWaiting && !isSending) {
        AlreadyReported(subject, onBack, onOpenMyReports, modifier)
        return
    }

    FormPage(
        title = "Подай сигнал",
        subtitle = null,
        submitText = "Изпрати сигнала",
        isBusy = isBusy,
        hasChanges = reason != null || details.isNotBlank(),
        problem = problem,
        onBack = onBack,
        onSubmit = {
            isSending = true
            onSubmit(reason, details) {
                problem = it
                isSending = it == null
            }
        },
        modifier = modifier
    ) {
        ReportedItem(subject)
        FormGroup(title = "Какъв е проблемът?") {
            Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReportReason.entries.forEach { option ->
                    RadioOption(
                        title = option.label,
                        body = if (option == ReportReason.CHILD_SAFETY) "При непосредствена опасност първо се обадете на 112." else null,
                        selected = option == reason,
                        onClick = {
                            reason = option
                            problem = null
                        },
                        modifier = Modifier.testTag("report_reason_${option.name}")
                    )
                }
            }
        }
        FormGroup(title = "Подробности") {
            LongTextField(
                value = details,
                onValueChange = {
                    details = it
                    problem = null
                },
                label = if (reason == ReportReason.OTHER) "Опишете проблема" else "Какво се случи (по желание)",
                max = ReportWorkflow.MAX_DETAILS,
                tag = "report_details"
            )
        }
        PrivacyNote(
            "Сигналът се вижда само от вас и от модераторите на УслугиБГ. Не казваме на другия човек кой го е подал." +
                if (subject.target.type == ReportType.MESSAGE) " Модераторите виждат само това съобщение, а не целия разговор." else ""
        )
    }
}

/** In place of the form while an earlier report about the same thing waits for its answer. */
@Composable
private fun AlreadyReported(subject: ReportSubject, onBack: () -> Unit, onOpenMyReports: () -> Unit, modifier: Modifier) {
    DirectoryListPage(title = "Подай сигнал", onBack = onBack, modifier = modifier) {
        item(key = "subject") { Column(modifier = Modifier.padding(horizontal = Space.screen)) { ReportedItem(subject) } }
        item(key = "waiting") {
            InlineMessage(
                text = "Вече подадохте сигнал за това и той чака преглед. Отговорът ще се появи в „Моите сигнали“.",
                tone = PillTone.Neutral,
                modifier = pageItem.testTag("report_waiting")
            )
        }
        item(key = "mine") {
            AppOutlinedButton(
                text = "Моите сигнали",
                onClick = onOpenMyReports,
                modifier = pageItem.testTag("report_open_mine")
            )
        }
    }
}

/** What is reported, in the words of whoever wrote it. */
@Composable
private fun ReportedItem(subject: ReportSubject) {
    val target = subject.target
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.xs)
    ) {
        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (target.type == ReportType.USER) target.type.label else "${target.type.label} от ${subject.author}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = target.quote.ifBlank { subject.author },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("report_quote")
            )
        }
    }
}

/* ── The person's own reports ── */

@Composable
fun MyReportsScreen(
    state: DirectoryState<List<ContentReport>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onDelete: (ContentReport) -> Unit,
    modifier: Modifier = Modifier
) {
    var deleting by remember { mutableStateOf<ContentReport?>(null) }
    DirectoryListPage(title = "Моите сигнали", onBack = onBack, modifier = modifier) {
        when (state) {
            DirectoryState.Loading -> items(3, key = { "skeleton_$it" }) { BusinessCardSkeleton(modifier = pageItem) }
            DirectoryState.Unavailable -> item(key = "unavailable") {
                EmptyState(
                    title = "Сигналите още не работят",
                    subtitle = "Опитайте отново по-късно.",
                    art = { SceneIllustration(SceneArt.Error, it) }
                )
            }
            is DirectoryState.Failed -> item(key = "failed") { InlineMessage(text = state.message, modifier = pageItem) }
            is DirectoryState.Ready -> {
                if (state.data.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Нямате сигнали",
                            subtitle = "Видите ли нещо нередно, натиснете „Подай сигнал“ в обявата, профила, отзива или чата.",
                            art = { SceneIllustration(SceneArt.Listings, it) }
                        )
                    }
                }
                items(state.data, key = { it.id }) { report ->
                    RequestCard(
                        title = report.reason.label,
                        kind = kindOf(report),
                        statusText = report.status.label,
                        tone = toneOf(report.status),
                        onOpen = null,
                        note = report.decisionNote,
                        onDelete = { deleting = report },
                        isBusy = isBusy
                    ) {
                        Body("„${report.target.quote}“")
                        if (report.details.isNotBlank()) Body("Вие написахте: ${report.details}")
                    }
                }
            }
        }
    }
    deleting?.let { report ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Изтриване на сигнала") },
            text = {
                Text(
                    if (report.status == ReportStatus.PENDING) {
                        "Сигналът още не е прегледан. Ако го изтриете, модераторите няма да го видят."
                    } else {
                        "Сигналът и отговорът се изтриват окончателно. Решението на модератора остава."
                    }
                )
            },
            confirmButton = {
                AppButton(
                    text = "Изтрий",
                    onClick = {
                        deleting = null
                        onDelete(report)
                    },
                    tone = ButtonTone.Danger,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag("my_reports_confirm_delete")
                )
            },
            dismissButton = { AppTextButton(text = "Отказ", onClick = { deleting = null }) }
        )
    }
}

private fun kindOf(report: ContentReport): String =
    listOf(report.target.type.label, formatRelativeTime(report.createdAt?.toDate())).filter { it.isNotBlank() }.joinToString(" · ")

private fun toneOf(status: ReportStatus): PillTone = when (status) {
    ReportStatus.PENDING -> PillTone.Warning
    ReportStatus.APPROVED -> PillTone.Success
    ReportStatus.REJECTED -> PillTone.Danger
}

/* ── The moderators' section ── */

class ReportActions(
    val onHideListing: (ContentReport, reason: String) -> Unit,
    val onRemoveReview: (ContentReport, reason: String) -> Unit,
    val onClose: (ContentReport, answer: String) -> Unit,
    val onReject: (ContentReport, reason: String) -> Unit,
    val onShowListing: (ServiceListing) -> Unit,
    /** The listing, the profile or the writer of a message. Chats stay private, also for moderators. */
    val onOpenTarget: (ReportTarget) -> Unit,
    val onOpenUser: (userId: String) -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.openReports(
    reports: List<ContentReport>,
    currentUserId: String,
    isBusy: Boolean,
    actions: ReportActions,
    ask: (Question) -> Unit
) {
    if (reports.isEmpty()) nothingWaits("Сигналите за обяви, профили, съобщения и отзиви се появяват тук.")
    items(reports, key = { it.id }) { report ->
        val target = report.target
        // Nobody learns who reported them, not even a moderator.
        val isOwnCase = ModerationWorkflow.concerns(target, currentUserId)
        QueueCard(
            title = report.reason.label,
            kind = kindOf(report),
            openText = when (target.type) {
                ReportType.LISTING, ReportType.SERVICE_REVIEW -> "Отвори обявата"
                ReportType.USER, ReportType.PROFILE_REVIEW -> "Отвори профила"
                ReportType.MESSAGE -> "Профил на автора"
            },
            onOpen = { actions.onOpenTarget(target) },
            onOpenUser = if (isOwnCase) null else ({ actions.onOpenUser(report.reporterId) }),
            moreLinks = { if (!isOwnCase) CopyAccountNumber(target.ownerId) }
        ) {
            Text(text = "„${target.quote}“", style = MaterialTheme.typography.bodyMedium)
            if (isOwnCase) {
                InlineMessage(text = ModerationWorkflow.OWN_CASE, tone = PillTone.Neutral)
            } else {
                if (report.details.isNotBlank()) Fact("Подателят пише", report.details)
                Decisions {
                    if (target.type == ReportType.LISTING) {
                        AppButton(
                            text = "Скрий обявата",
                            onClick = { ask(hiding(report) { reason -> actions.onHideListing(report, reason) }) },
                            enabled = !isBusy,
                            height = ControlHeight.medium,
                            modifier = Modifier.testTag("report_hide")
                        )
                    }
                    if (target.type.isReview) {
                        AppButton(
                            text = "Премахни отзива",
                            onClick = { ask(removing { reason -> actions.onRemoveReview(report, reason) }) },
                            enabled = !isBusy,
                            tone = ButtonTone.Danger,
                            height = ControlHeight.medium,
                            modifier = Modifier.testTag("report_remove_review")
                        )
                    }
                    AppOutlinedButton(
                        text = "Приключи",
                        onClick = { ask(closing { answer -> actions.onClose(report, answer) }) },
                        enabled = !isBusy,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("report_close")
                    )
                    AppOutlinedButton(
                        text = "Откажи",
                        onClick = { ask(rejecting { reason -> actions.onReject(report, reason) }) },
                        enabled = !isBusy,
                        contentColor = MaterialTheme.colorScheme.error,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("report_reject")
                    )
                }
            }
        }
    }
}

/** Only the owner of УслугиБГ can stop an account, in Firebase, and finds it there by this number. */
@Composable
private fun CopyAccountNumber(userId: String) {
    val context = LocalContext.current
    var isCopied by rememberSaveable(userId) { mutableStateOf(false) }
    AppTextButton(
        text = if (isCopied) "Номерът е копиран" else "Копирай номера на профила",
        leadingIcon = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
        onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Номер на профила", userId))
            isCopied = clipboard != null
        },
        modifier = Modifier.testTag("report_copy_account")
    )
}

internal fun LazyListScope.hiddenListings(
    listings: List<ServiceListing>,
    currentUserId: String,
    isBusy: Boolean,
    actions: ReportActions,
    ask: (Question) -> Unit
) {
    items(listings, key = { "listing_${it.id}" }) { listing ->
        QueueCard(
            title = listing.title,
            kind = listOf("Обява", listing.ownerName, listing.ownerCity).filter { it.isNotBlank() }.joinToString(" · "),
            openText = "Отвори обявата",
            onOpen = { actions.onOpenTarget(ReportTarget(ReportType.LISTING, listing.id, ownerId = listing.ownerId)) }
        ) {
            Fact("Причина", listing.hiddenReason)
            if (listing.ownerId == currentUserId) {
                InlineMessage(text = ModerationWorkflow.OWN_CASE, tone = PillTone.Neutral)
            } else {
                Decisions {
                    AppButton(
                        text = "Покажи отново",
                        onClick = {
                            ask(
                                Question(
                                    title = "Показване на обявата",
                                    text = "„${listing.title}“ става такава, каквато собственикът я е оставил: активна или на пауза.",
                                    button = "Покажи",
                                    onConfirm = { actions.onShowListing(listing) }
                                )
                            )
                        },
                        enabled = !isBusy,
                        height = ControlHeight.medium,
                        modifier = Modifier.testTag("listing_show")
                    )
                }
            }
        }
    }
}

private fun hiding(report: ContentReport, onConfirm: (String) -> Unit) = Question(
    title = "Скриване на обявата",
    text = "„${report.target.quote}“ изчезва за всички. Собственикът ще прочете причината и ще може само да изтрие обявата.",
    button = "Скрий обявата",
    needsReason = true,
    reasonLabel = "Причина за собственика",
    onConfirm = onConfirm
)

private fun removing(onConfirm: (String) -> Unit) = Question(
    title = "Премахване на отзива",
    text = "Отзивът и оценката се изтриват. Това не може да се върне. Причината остава в дневника на модераторите.",
    button = "Премахни отзива",
    isDangerous = true,
    needsReason = true,
    onConfirm = onConfirm
)

private fun closing(onConfirm: (String) -> Unit) = Question(
    title = "Приключване на сигнала",
    text = "Използвайте го, когато проблемът е решен по друг начин, например профилът е спрян.",
    button = "Приключи",
    needsReason = true,
    reasonLabel = "Отговор до подателя",
    suggestedReason = ModerationWorkflow.CLOSED_ANSWER,
    onConfirm = onConfirm
)

private fun rejecting(onConfirm: (String) -> Unit) = Question(
    title = "Отказ на сигнала",
    text = "Напишете защо няма нарушение. Подателят ще прочете текста.",
    button = "Откажи сигнала",
    isDangerous = true,
    needsReason = true,
    reasonLabel = "Отговор до подателя",
    onConfirm = onConfirm
)

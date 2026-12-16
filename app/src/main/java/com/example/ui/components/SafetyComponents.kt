package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.safety.LegalLinks
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Space

internal const val NO_APP_FOR_LINK = "Няма приложение, което да отвори връзката."

/** How things stand between the signed-in person and somebody else, and what can be done about it. */
class PersonSafety(
    val onReport: () -> Unit,
    val onBlock: () -> Unit,
    val onUnblock: () -> Unit,
    val isBlocked: Boolean = false,
    /** The other one deleted their account. */
    val hasLeft: Boolean = false
)

/** The three dots in a chat and on a profile. [onReport] can lead through a step of its own. */
@Composable
fun PersonMenu(
    name: String,
    safety: PersonSafety,
    modifier: Modifier = Modifier,
    onReport: () -> Unit = safety.onReport
) {
    var isOpen by remember { mutableStateOf(false) }
    var isAsking by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { isOpen = true }, modifier = Modifier.testTag("person_menu")) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Още действия", tint = MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            PersonMenuItem(Icons.Rounded.OutlinedFlag, "Подай сигнал", "person_menu_report") {
                isOpen = false
                onReport()
            }
            PersonMenuItem(Icons.Rounded.Block, if (safety.isBlocked) "Отблокирай" else "Блокирай", "person_menu_block") {
                isOpen = false
                if (safety.isBlocked) safety.onUnblock() else isAsking = true
            }
        }
    }
    if (isAsking) {
        BlockDialog(
            name = name,
            onConfirm = {
                isAsking = false
                safety.onBlock()
            },
            onDismiss = { isAsking = false }
        )
    }
}

@Composable
private fun PersonMenuItem(icon: ImageVector, text: String, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text = text, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    )
}

@Composable
private fun BlockDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        icon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Блокиране на $name") },
        text = {
            Text(
                "Този човек няма да може да ви пише и да ви изпраща поръчки. Няма да виждате обявите и чата му. " +
                    "Не му казваме, че е блокиран.\n\n" +
                    "Той все още ще вижда вашите обяви и телефона в тях. Започнатите поръчки остават. " +
                    "Отблокирате от Профил → „Блокирани хора“."
            )
        },
        confirmButton = {
            AppButton(
                text = "Блокирай",
                onClick = onConfirm,
                tone = ButtonTone.Danger,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("person_block_confirm")
            )
        },
        dismissButton = { AppTextButton(text = "Отказ", onClick = onDismiss) }
    )
}

/**
 * Something to read with its button at the end of the line. With large letters or on a narrow phone
 * the button moves below, so no word is broken.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RowWithButton(
    button: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.xs, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        Box(modifier = Modifier.align(Alignment.CenterVertically)) { button() }
    }
}

/** Stands in place of the message field or the buttons when this person cannot be written to. */
@Composable
fun ClosedBar(
    text: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    actionTag: String? = null,
    onAction: () -> Unit = {}
) {
    val words: @Composable () -> Unit = {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
    BottomActions(modifier = modifier) {
        if (actionText == null) {
            words()
        } else {
            RowWithButton(
                button = {
                    AppOutlinedButton(
                        text = actionText,
                        onClick = onAction,
                        height = ControlHeight.medium,
                        modifier = Modifier.tagIf(actionTag)
                    )
                }
            ) { words() }
        }
    }
}

/** In place of the status while a moderator keeps the listing hidden. */
@Composable
fun HiddenListingBadge(modifier: Modifier = Modifier) {
    StatusPill(
        text = "Скрита от модератор",
        tone = PillTone.Danger,
        icon = Icons.Rounded.VisibilityOff,
        compact = true,
        modifier = modifier
    )
}

/** What the owner of a hidden listing, or a moderator, has to know about it. */
@Composable
fun HiddenListingNotice(reason: String, isOwner: Boolean, modifier: Modifier = Modifier) {
    val why = if (reason.isBlank()) "" else " Причина: ${reason.trim().removeSuffix(".")}."
    InlineMessage(
        text = if (isOwner) {
            "Модератор скри обявата.$why Никой друг не я вижда. Можете само да я изтриете."
        } else {
            "Обявата е скрита.$why Виждат я само собственикът и модераторите."
        },
        tone = PillTone.Danger,
        icon = Icons.Rounded.VisibilityOff,
        modifier = modifier
    )
}

/** The flag on a review somebody else wrote. It reaches into the card's edge, so the flag itself lines up with the text. */
@Composable
fun ReportReviewButton(author: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .offset(x = 12.dp)
            .testTag("report_review")
    ) {
        Icon(
            imageVector = Icons.Rounded.OutlinedFlag,
            contentDescription = "Подай сигнал за отзива от $author",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal class LegalPage(val title: String, val link: String, val tag: String)

/** The pages that are online. */
internal fun LegalLinks.pages(): List<LegalPage> = listOf(
    LegalPage("Политика за поверителност", privacy, "legal_privacy"),
    LegalPage("Общи условия", terms, "legal_terms")
).filter { it.link.isNotBlank() }

/** The privacy policy and the terms of use as two quiet links. Nothing is shown until they are online. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegalLinkButtons(links: LegalLinks, modifier: Modifier = Modifier) {
    if (links.isEmpty) return
    val context = LocalContext.current
    var hasFailed by remember { mutableStateOf(false) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
            links.pages().forEach { page ->
                AppTextButton(
                    text = page.title,
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = { hasFailed = !openLink(context, page.link) },
                    maxLines = 2,
                    modifier = Modifier.testTag(page.tag)
                )
            }
        }
        if (hasFailed) {
            Text(
                text = NO_APP_FOR_LINK,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

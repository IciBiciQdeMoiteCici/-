package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.safety.ErasureStep
import com.example.ui.AccountDeletionState
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppTextButton
import com.example.ui.components.AppTopBar
import com.example.ui.components.ButtonTone
import com.example.ui.components.CheckOption
import com.example.ui.components.EmptyState
import com.example.ui.components.InlineMessage
import com.example.ui.components.PillTone
import com.example.ui.components.SceneArt
import com.example.ui.components.SceneIllustration
import com.example.ui.components.SuccessBadge
import com.example.ui.components.countLabel
import com.example.ui.theme.Space
import com.example.ui.theme.extended

/** The last step has no [ErasureStep], because it is not about the database. */
private const val LAST_STEP = "Вход в УслугиБГ и данни на този телефон"

/**
 * Before anything happens: what is deleted, what stays, and the first of two confirmations. The second
 * one is Google's own window.
 */
@Composable
fun AccountDeletionScreen(
    userEmail: String?,
    unfinishedOrders: Int,
    state: AccountDeletionState.Idle,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var understood by rememberSaveable { mutableStateOf(false) }
    FormPage(
        title = "Изтриване на акаунта",
        subtitle = userEmail,
        submitText = "Изтрий акаунта",
        submitTone = ButtonTone.Danger,
        canSubmit = understood,
        busyText = "Потвърждаване…",
        isBusy = state.isBusy,
        hasChanges = false,
        problem = state.problem ?: state.note,
        problemTone = if (state.problem != null) PillTone.Danger else PillTone.Neutral,
        // While Google asks, its own window has the way back.
        onBack = { if (!state.isBusy) onBack() },
        onSubmit = onDelete,
        modifier = modifier
    ) {
        Text(
            text = "Акаунтът ви и данните в него се изтриват веднага. После не могат да се върнат.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = Space.xs)
        )
        if (unfinishedOrders > 0) {
            InlineMessage(
                text = "Имате ${countLabel(unfinishedOrders, "незавършена поръчка", "незавършени поръчки")}. " +
                    "Статусът става „Отменена“, без известие до другия човек. Ако трябва, първо му пишете.",
                tone = PillTone.Warning,
                modifier = Modifier
                    .padding(top = Space.md)
                    .testTag("deletion_open_orders")
            )
        }
        FactCard(
            title = "Какво се изтрива",
            icon = Icons.Rounded.DeleteOutline,
            tint = MaterialTheme.colorScheme.error,
            facts = listOf(
                "Профилът ви: име, снимка, телефон, описания и портфолио",
                "Обявите ви и отзивите под тях",
                "Чатовете и съобщенията ви, и при другия човек",
                "Отзивите, които сте писали, и отзивите за вас",
                "Заявките ви до фирмения каталог. Фирма, която управлявате, се скрива, докато модератор я прегледа.",
                "Известията, любимите и настройките",
                "Входът ви в УслугиБГ. Google акаунтът ви не се променя."
            )
        )
        FactCard(
            title = "Какво остава",
            icon = Icons.Rounded.Schedule,
            tint = MaterialTheme.colorScheme.primary,
            facts = listOf(
                "Поръчките при другия човек, но без името ви и без вашия текст. Незавършените стават „Отменена“.",
                "За 12 месеца: сигнали за вас и решенията по тях, дневникът на фирмения каталог и бележка, че акаунтът е изтрит. Пазим ги при спорове и измами.",
                "До 180 дни: копия на записа за входа в системите на Google"
            )
        )
        CheckOption(
            title = "Разбирам, че това е окончателно",
            checked = understood,
            onClick = { if (!state.isBusy) understood = !understood },
            modifier = Modifier
                .padding(top = Space.lg)
                .testTag("deletion_understood")
        )
        Text(
            text = "Накрая Google ще ви попита кой сте. Изберете същия акаунт.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.sm)
        )
    }
}

/** A short list that belongs together, for example what is deleted and what stays. */
@Composable
internal fun FactCard(title: String, icon: ImageVector, tint: Color, facts: List<String>) {
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.md)
    ) {
        Column(modifier = Modifier.padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            facts.forEach { fact ->
                Row {
                    // Beside the middle of the first line, at any font size.
                    val firstLine = with(LocalDensity.current) { MaterialTheme.typography.bodyMedium.fontSize.toDp() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(22.dp)
                            .padding(top = firstLine / 2)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(MaterialTheme.colorScheme.outline, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = fact, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** From the first deleted thing to the last page. Meanwhile nothing else of the app is shown. */
@Composable
fun AccountDeletionProgressScreen(
    state: AccountDeletionState,
    onRetry: () -> Unit,
    onConfirmAgain: () -> Unit,
    onSignOut: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Leaving the app with Back would only pause the deletion. The Home gesture still works.
    BackHandler(enabled = state is AccountDeletionState.Running) {}
    BackHandler(enabled = state is AccountDeletionState.Done, onBack = onFinish)
    when (state) {
        is AccountDeletionState.Running -> Progress(state.step, modifier)

        is AccountDeletionState.Interrupted -> Message(modifier) {
            EmptyState(
                title = "Изтриването спря",
                subtitle = state.problem,
                art = { SceneIllustration(SceneArt.Error, it) },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            AppButton(
                text = "Опитай отново",
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deletion_retry")
            )
            SmallNote("Може и да затворите приложението. Ще продължим, когато го отворите пак.")
        }

        is AccountDeletionState.ConfirmAgain -> Message(modifier) {
            EmptyState(
                title = "Остана само входът",
                subtitle = "Данните ви са изтрити. За да изтрием и входа ви, Google трябва да потвърди още веднъж, че сте вие.",
                art = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .background(MaterialTheme.extended.offerContainer, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            )
            if (state.problem != null) InlineMessage(text = state.problem)
            AppButton(
                text = "Потвърди с Google",
                onClick = onConfirmAgain,
                loading = state.isBusy,
                loadingText = "Потвърждаване…",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deletion_confirm_again")
            )
            AppTextButton(
                text = "Изход без потвърждение",
                onClick = onSignOut,
                enabled = !state.isBusy,
                modifier = Modifier.testTag("deletion_signout")
            )
            SmallNote("Ако излезете, ще изтрием входа, когато влезете отново.")
        }

        AccountDeletionState.Done -> Message(modifier) {
            SuccessBadge()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(top = Space.xs, bottom = Space.sm)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = "Акаунтът ви е изтрит",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Ако някой ден влезете отново със същия Google акаунт, започвате с нов и празен профил.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            AppButton(
                text = "Готово",
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deletion_done")
            )
        }

        is AccountDeletionState.Idle -> Unit
    }
}

/** One thing to read and one thing to do, in the middle of the page. */
@Composable
private fun Message(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(Space.xl)
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.sm),
            content = content
        )
    }
}

@Composable
private fun SmallNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Progress(step: ErasureStep?, modifier: Modifier) {
    val steps = ErasureStep.entries.map { it.label } + LAST_STEP
    val current = step?.ordinal ?: steps.lastIndex
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AppTopBar(title = "Изтриване на акаунта")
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Text(
                    text = "Обикновено отнема няколко секунди. Не затваряйте приложението.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = Space.xs)
                )
                Text(
                    text = "Стъпка ${current + 1} от ${steps.size}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = Space.lg, bottom = Space.xs)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = "Стъпка ${current + 1} от ${steps.size}: ${steps[current]}"
                        }
                        .testTag("deletion_step")
                )
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = Space.xs)) {
                        steps.forEachIndexed { index, label -> StepRow(label, index.compareTo(current)) }
                    }
                }
                Spacer(modifier = Modifier.height(Space.xl))
            }
        }
    }
}

/** [position] is below zero for what is done, zero for what happens now and above zero for what comes. */
@Composable
private fun StepRow(label: String, position: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = Space.md, vertical = Space.xs)
            .semantics(mergeDescendants = true) {
                stateDescription = if (position < 0) "Готово" else if (position == 0) "В момента" else "Предстои"
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp)) {
            when {
                position < 0 -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.extended.success)
                position == 0 -> CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                else -> Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Spacer(modifier = Modifier.width(Space.sm))
        Text(
            text = label,
            style = if (position == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (position > 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

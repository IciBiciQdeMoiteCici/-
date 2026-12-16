package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

/*
 * Shared chrome for the multi-step flows (publishing a listing, first-run profile setup):
 * a header with progress and the step's question, a footer with the error line and the
 * Back/Next actions, and the large single-choice cards both flows open with.
 */

/**
 * Step change: a short shared-axis slide in the direction of travel. With reduced motion
 * it is a plain cross-fade.
 */
fun wizardStepTransform(forward: Boolean, reducedMotion: Boolean): ContentTransform {
    if (reducedMotion) {
        return fadeIn(tween(Motion.FAST)) togetherWith fadeOut(tween(Motion.FAST))
    }
    val enter = slideInHorizontally(tween(Motion.STANDARD, easing = Motion.EmphasizedDecelerate)) { width ->
        if (forward) width / 5 else -width / 5
    } + fadeIn(tween(Motion.STANDARD, delayMillis = 40))
    val exit = slideOutHorizontally(tween(Motion.FAST, easing = Motion.EmphasizedAccelerate)) { width ->
        if (forward) -width / 5 else width / 5
    } + fadeOut(tween(Motion.FAST))
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        sizeTransform = SizeTransform(clip = false)
    )
}

/**
 * Title row ("Нова обява · Стъпка 3 от 9"), segmented progress and the current step's question
 * with one line of help. The question is a heading and is announced when the step changes.
 */
@Composable
fun WizardHeader(
    title: String,
    stepIndex: Int,
    total: Int,
    headline: String,
    hint: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backTag: String? = null
) {
    val reduced = LocalReducedMotion.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 6.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (onBack != null) 4.dp else Space.screen, end = Space.screen),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.tagIf(backTag)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp)
            )
            Text(
                text = "Стъпка ${stepIndex + 1} от $total",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StepProgress(
            current = stepIndex,
            total = total,
            modifier = Modifier.padding(horizontal = Space.screen)
        )
        Spacer(modifier = Modifier.height(16.dp))
        AnimatedContent(
            targetState = headline to hint,
            transitionSpec = {
                if (reduced) {
                    fadeIn(tween(Motion.FAST)) togetherWith fadeOut(tween(Motion.FAST))
                } else {
                    fadeIn(tween(Motion.STANDARD, delayMillis = 40)) togetherWith fadeOut(tween(Motion.FAST))
                }
            },
            label = "wizard_step_title"
        ) { (shownHeadline, shownHint) ->
            Column(modifier = Modifier.padding(horizontal = Space.screen)) {
                Text(
                    text = shownHeadline,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                if (shownHint.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = shownHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Bottom action area: the validation message (kept readable while it animates out), a
 * hairline, then the actions row supplied by the flow.
 */
@Composable
fun WizardFooter(
    validationError: String?,
    modifier: Modifier = Modifier,
    errorTag: String? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val lastError = remember { mutableStateOf("") }
    SideEffect { validationError?.let { lastError.value = it } }
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AnimatedVisibility(
                visible = validationError != null,
                enter = fadeIn(tween(Motion.FAST)) + expandVertically(tween(Motion.STANDARD)),
                exit = fadeOut(tween(Motion.FAST)) + shrinkVertically(tween(Motion.FAST))
            ) {
                InlineMessage(
                    text = validationError ?: lastError.value,
                    modifier = Modifier
                        .padding(horizontal = Space.screen)
                        .padding(top = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .tagIf(errorTag)
                )
            }
            HairlineDivider(modifier = Modifier.padding(top = 10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.screen, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/** Section title inside a step. */
@Composable
fun StepSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier.semantics { heading() }
    )
}

/** Large single-choice card: icon, title, one line of explanation and a radio mark. */
@Composable
fun ChoiceCard(
    title: String,
    body: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    container: Color = MaterialTheme.extended.offerContainer
) {
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(Radius.lg),
        color = if (selected) container else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.extended.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.RadioButton }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            RadioMark(selected = selected, accent = accent)
        }
    }
}

/** Filled circle with a tick when selected, an empty ring otherwise. Decorative. */
@Composable
fun RadioMark(selected: Boolean, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) accent else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            )
        }
    }
}

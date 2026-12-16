package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.Charcoal
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.Elevation
import com.example.ui.theme.Graphite
import com.example.ui.theme.HeartRed
import com.example.ui.theme.IconSize
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.Motion
import com.example.ui.theme.Navy100
import com.example.ui.theme.Navy800
import com.example.ui.theme.Orange100
import com.example.ui.theme.Orange900
import com.example.ui.theme.Radius
import com.example.ui.theme.Sand200
import com.example.ui.theme.Sand400
import com.example.ui.theme.Space
import com.example.ui.theme.Success100
import com.example.ui.theme.Success700
import com.example.ui.theme.Teal100
import com.example.ui.theme.Teal900
import com.example.ui.theme.Warning100
import com.example.ui.theme.Warning700
import com.example.ui.theme.extended
import kotlinx.coroutines.launch

/* ───────────────────────── Interaction ───────────────────────── */

fun Modifier.tagIf(tag: String?): Modifier = if (tag.isNullOrBlank()) this else this.testTag(tag)

/** Subtle press-down scale shared by every tappable surface; off when animations are off. */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier {
    val reduced = LocalReducedMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 900f),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/* ───────────────────────── Buttons ───────────────────────── */

enum class ButtonTone { Primary, Secondary, Highlight, Danger }

/** Leading icon of [AppButton] and [AppOutlinedButton], and the gap between it and the label. */
private val ButtonIconSize = 20.dp
private val ButtonIconGap = 8.dp

/** Spinner of a loading [AppButton], and the gap between it and the loading label. */
private val ButtonSpinnerSize = 18.dp
private val ButtonSpinnerGap = 10.dp

/** So pixel rounding in a row of buttons never tips a label that just fits into "…". */
private val ButtonRoundingSpare = 1.dp

/** Label style shared by [AppButton] and [AppOutlinedButton]. */
@Composable
@ReadOnlyComposable
private fun buttonLabelStyle(): TextStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)

/**
 * The widths [AppButton] and [AppOutlinedButton] need to show a label whole, on one line, at the
 * user's font size. Tight rows of buttons use them to pick labels that fit instead of letting one
 * end in "…". Get one with [rememberButtonWidths].
 */
@Stable
class ButtonWidths internal constructor(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val density: Density
) {
    /** For [text], after a leading icon when [withIcon]; [outlined] for an [AppOutlinedButton]. */
    fun forLabel(text: String, withIcon: Boolean = false, outlined: Boolean = false): Dp =
        textWidth(text) +
            (if (withIcon) ButtonIconSize + ButtonIconGap else 0.dp) +
            (if (outlined) Space.md else Space.lg) * 2 +
            ButtonRoundingSpare

    /** For [text] beside the spinner of a loading [AppButton]. */
    fun forLoadingLabel(text: String): Dp =
        textWidth(text) + ButtonSpinnerSize + ButtonSpinnerGap + Space.lg * 2 + ButtonRoundingSpare

    private fun textWidth(text: String): Dp = with(density) {
        measurer.measure(text = text, style = style, softWrap = false, maxLines = 1).size.width.toDp()
    }
}

@Composable
fun rememberButtonWidths(): ButtonWidths {
    val measurer = rememberTextMeasurer()
    val style = buttonLabelStyle()
    val density = LocalDensity.current
    return remember(measurer, style, density) { ButtonWidths(measurer, style, density) }
}

/**
 * The one filled button of the app. Loading keeps the button's colour and width and swaps
 * the label for a spinner, so the layout never jumps while Firestore works. With
 * [loadingLabelShown] false the spinner shows alone, for buttons too narrow for the loading
 * label; screen readers still announce it.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
    loadingLabelShown: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    tone: ButtonTone = ButtonTone.Primary,
    height: Dp = ControlHeight.large,
    shape: Shape = RoundedCornerShape(Radius.md)
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (tone) {
        ButtonTone.Primary -> scheme.primary to scheme.onPrimary
        ButtonTone.Secondary -> scheme.secondary to scheme.onSecondary
        ButtonTone.Highlight -> scheme.tertiary to scheme.onTertiary
        ButtonTone.Danger -> scheme.error to scheme.onError
    }
    val looksEnabled = enabled || loading
    val bg by animateColorAsState(
        targetValue = if (looksEnabled) container else scheme.onSurface.copy(alpha = 0.10f),
        animationSpec = tween(Motion.FAST),
        label = "btn_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (looksEnabled) content else scheme.onSurface.copy(alpha = 0.42f),
        animationSpec = tween(Motion.FAST),
        label = "btn_fg"
    )
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = shape,
        color = bg,
        contentColor = fg,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = height)
                .padding(horizontal = Space.lg),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = loading,
                transitionSpec = {
                    fadeIn(tween(Motion.FAST)) togetherWith fadeOut(tween(Motion.INSTANT))
                },
                contentAlignment = Alignment.Center,
                label = "btn_content"
            ) { isLoading ->
                val busyLabel = loadingText ?: text
                val spinnerOnly = isLoading && !loadingLabelShown
                Row(
                    // The spinner is its own accessibility node, so the hidden label goes on the row,
                    // which merges into the button.
                    modifier = if (spinnerOnly) Modifier.semantics { contentDescription = busyLabel } else Modifier,
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(ButtonSpinnerSize),
                            color = fg,
                            strokeWidth = 2.dp
                        )
                        if (!spinnerOnly) {
                            Spacer(modifier = Modifier.width(ButtonSpinnerGap))
                            Text(
                                text = busyLabel,
                                style = buttonLabelStyle(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        if (leadingIcon != null) {
                            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(ButtonIconSize))
                            Spacer(modifier = Modifier.width(ButtonIconGap))
                        }
                        Text(
                            text = text,
                            style = buttonLabelStyle(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (trailingIcon != null) {
                            Spacer(modifier = Modifier.width(ButtonIconGap))
                            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(ButtonIconSize))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Quiet companion to [AppButton]: white fill, warm hairline, navy label. With the error colour
 * as [contentColor] it becomes the destructive secondary button, and its outline turns red too,
 * so "Изтрий" never looks like an ordinary action.
 */
@Composable
fun AppOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = ControlHeight.large,
    shape: Shape = RoundedCornerShape(Radius.md)
) {
    val interaction = remember { MutableInteractionSource() }
    val destructive = contentColor == MaterialTheme.colorScheme.error
    val fg = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
    val outline = when {
        !enabled -> Sand200
        destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.38f)
        else -> Sand400
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = fg,
        border = BorderStroke(1.dp, outline),
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction)
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = height)
                .padding(horizontal = Space.md),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(ButtonIconSize))
                Spacer(modifier = Modifier.width(ButtonIconGap))
            }
            Text(
                text = text,
                style = buttonLabelStyle(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tertiary action: label only, in the brand colour, for "see all", "change", "cancel" and links
 * inside cards. The visible pill is [ControlHeight.small] but the touch target stays 48 dp.
 * [color] takes the error colour for a destructive tertiary action.
 */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    /** What a screen reader says instead of [text], when the short label needs context. */
    contentDescription: String? = null,
    /** More than one only for a label that must stay readable with large letters. */
    maxLines: Int = 1
) {
    val interaction = remember { MutableInteractionSource() }
    val fg = if (enabled) color else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
    // A clickable Material 3 Surface already pads its touch area to 48 dp around the visible pill.
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Radius.pill),
        color = Color.Transparent,
        contentColor = fg,
        interactionSource = interaction,
        modifier = modifier
            .pressScale(interaction, 0.96f)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = ControlHeight.small)
                .padding(
                    start = if (leadingIcon != null) 10.dp else 12.dp,
                    end = if (trailingIcon != null) 8.dp else 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(IconSize.md))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = if (maxLines > 1) Modifier.weight(1f, fill = false) else Modifier
            )
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Round icon button used in headers and over photos; keeps a 48 dp touch target. */
@Composable
fun IconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    badgeCount: Int = 0,
    bordered: Boolean = true,
    elevated: Boolean = false,
    size: Dp = 44.dp,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    Box(modifier = modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = containerColor,
            contentColor = if (enabled) contentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
            border = if (bordered) BorderStroke(1.dp, MaterialTheme.extended.cardBorder) else null,
            shadowElevation = if (elevated) Elevation.raised else 0.dp,
            interactionSource = interaction,
            modifier = Modifier
                .size(size)
                .pressScale(interaction, 0.92f)
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
        if (badgeCount > 0) {
            CountBadge(
                count = badgeCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 0.dp)
            )
        }
    }
}

/** Orange count bubble for unread items. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Surface(
        shape = RoundedCornerShape(Radius.pill),
        color = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = modifier.defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 5.dp)) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

/* ───────────────────────── Surfaces ───────────────────────── */

/** White card on the warm page: hairline border, no shadow unless it floats. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(Radius.lg),
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
    shadow: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            shape = shape,
            color = color,
            border = border,
            shadowElevation = shadow,
            interactionSource = interaction,
            modifier = modifier.pressScale(interaction, 0.985f)
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = color,
            border = border,
            shadowElevation = shadow,
            modifier = modifier
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** Section title with an optional "see all" action. Headings are marked for TalkBack. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTag: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            AppTextButton(
                text = actionLabel,
                onClick = onAction,
                trailingIcon = Icons.Rounded.ChevronRight,
                modifier = Modifier.tagIf(actionTag)
            )
        }
    }
}

/** Consistent top bar for pushed screens. Draws under the status bar like the rest of the app. */
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backTag: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    titleContent: (@Composable RowScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = containerColor, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .heightIn(min = 64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.tagIf(backTag)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
            } else {
                Spacer(modifier = Modifier.width(Space.sm))
            }
            if (titleContent != null) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    content = titleContent
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp, end = 8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            actions()
        }
    }
}

/** Large title header for the top-level tabs; sits below the status bar. */
@Composable
fun TabHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Space.screen, end = 12.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

/** Paper strip behind the transparent status bar so scrolled content never runs under the icons. */
@Composable
fun StatusBarScrim(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(color)
    )
}

/* ───────────────────────── Pills, chips, tags ───────────────────────── */

enum class PillTone { Neutral, Primary, Request, Success, Warning, Danger, Highlight, OnImage }

@Composable
fun pillColors(tone: PillTone): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val ext = MaterialTheme.extended
    return when (tone) {
        PillTone.Neutral -> scheme.surfaceContainer to scheme.onSurfaceVariant
        PillTone.Primary -> ext.offerContainer to ext.onOfferContainer
        PillTone.Request -> ext.requestContainer to ext.onRequestContainer
        PillTone.Success -> ext.successContainer to ext.onSuccessContainer
        PillTone.Warning -> ext.warningContainer to ext.onWarningContainer
        PillTone.Danger -> scheme.errorContainer to scheme.onErrorContainer
        PillTone.Highlight -> ext.highlightContainer to ext.onHighlightContainer
        PillTone.OnImage -> Color.White.copy(alpha = 0.94f) to Navy800
    }
}

@Composable
fun StatusPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
    icon: ImageVector? = null,
    compact: Boolean = false
) {
    val (bg, fg) = pillColors(tone)
    Surface(shape = RoundedCornerShape(Radius.pill), color = bg, contentColor = fg, modifier = modifier) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(if (compact) 12.dp else 14.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Small static chip for subcategories, tags and skills. */
@Composable
fun TagChip(text: String, modifier: Modifier = Modifier, tone: PillTone = PillTone.Neutral) {
    val (bg, fg) = pillColors(tone)
    Surface(shape = RoundedCornerShape(Radius.xs), color = bg, contentColor = fg, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/** Material filter chip in the app's colours: navy when selected, white with a hairline otherwise. */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = leadingIcon?.let { icon ->
            { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
        },
        trailingIcon = trailingIcon?.let { icon ->
            { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
        },
        shape = RoundedCornerShape(Radius.pill),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.surfaceContainerLowest,
            labelColor = scheme.onSurface,
            iconColor = scheme.onSurfaceVariant,
            selectedContainerColor = scheme.primary,
            selectedLabelColor = scheme.onPrimary,
            selectedLeadingIconColor = scheme.onPrimary,
            selectedTrailingIconColor = scheme.onPrimary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = Sand400,
            selectedBorderColor = scheme.primary,
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp
        ),
        modifier = modifier.heightIn(min = 36.dp)
    )
}

/* ───────────────────────── Rating & price ───────────────────────── */

/** Five stars with fractional fill (e.g. 4.5 shows half a star). Purely visual; pair with text. */
@Composable
fun RatingStars(
    rating: Double,
    modifier: Modifier = Modifier,
    starSize: Dp = 14.dp,
    color: Color = MaterialTheme.extended.star,
    emptyColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(5) { index ->
            val fill = (rating - index).coerceIn(0.0, 1.0).toFloat()
            Box(modifier = Modifier.size(starSize)) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = emptyColor, modifier = Modifier.matchParentSize())
                if (fill > 0f) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithContent {
                                clipRect(right = size.width * fill) { this@drawWithContent.drawContent() }
                            }
                    )
                }
            }
        }
    }
}

/**
 * "★ 4.8 (12)". With no reviews it shows "Без отзиви", or nothing at all when [showEmpty] is
 * false: cards only show a rating that real reviews back up.
 */
@Composable
fun RatingInline(
    average: Double,
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    mutedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    showEmpty: Boolean = true
) {
    if (count <= 0) {
        if (!showEmpty) return
        Text(
            text = "Без отзиви",
            style = MaterialTheme.typography.labelMedium,
            color = mutedColor,
            modifier = modifier
        )
        return
    }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Рейтинг ${"%.1f".format(average)} от 5, ${countLabel(count, "отзив", "отзива")}"
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.extended.star, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = String.format(java.util.Locale.US, "%.1f", average),
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
        Text(
            text = " ($count)",
            style = MaterialTheme.typography.labelMedium,
            color = mutedColor
        )
    }
}

/** Price set as the hero of a listing: bold amount, small unit. Requests read as a budget. */
@Composable
fun PriceLabel(
    amountEur: Int,
    modifier: Modifier = Modifier,
    unit: String = "",
    prefix: String? = null,
    large: Boolean = false,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        if (!prefix.isNullOrBlank()) {
            Text(
                text = "$prefix ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = if (large) 4.dp else 2.dp)
            )
        }
        Text(
            text = formatEuro(amountEur),
            style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1
        )
        if (unit.isNotBlank()) {
            Text(
                text = " $unit",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(bottom = if (large) 4.dp else 2.dp)
            )
        }
    }
}

/* ───────────────────────── Favorite ───────────────────────── */

/**
 * Heart toggle. It only animates when [isFavorite] changes, i.e. when the stored favourite
 * state actually flips, so the heart can never show a state the data does not have.
 */
@Composable
fun FavoriteToggle(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onImage: Boolean = false,
    tag: String? = null
) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val heartScale = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var lastValue by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (isFavorite != lastValue) {
            lastValue = isFavorite
            if (!reduced) {
                if (isFavorite) {
                    launch {
                        burst.snapTo(0f)
                        burst.animateTo(1f, tween(Motion.SLOW, easing = Motion.OutExpo))
                    }
                    heartScale.snapTo(0.55f)
                    heartScale.animateTo(1f, spring(dampingRatio = 0.36f, stiffness = 520f))
                } else {
                    heartScale.snapTo(0.85f)
                    heartScale.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 700f))
                }
            }
        }
    }

    val idleTint = if (onImage) Charcoal else MaterialTheme.colorScheme.onSurfaceVariant
    val tint by animateColorAsState(
        targetValue = if (isFavorite) HeartRed else idleTint,
        animationSpec = tween(Motion.FAST),
        label = "heart_tint"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .tagIf(tag)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = if (isFavorite) "Премахни от любими" else "Запази в любими"
            ) {
                if (!isFavorite) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .semantics {
                stateDescription = if (isFavorite) "В любими" else "Не е в любими"
            },
        contentAlignment = Alignment.Center
    ) {
        if (onImage) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .shadow(3.dp, CircleShape)
                    .background(Color.White, CircleShape)
            )
        }
        val burstProgress = burst.value
        if (burstProgress < 1f) {
            Canvas(modifier = Modifier.size(44.dp)) {
                drawCircle(
                    color = HeartRed.copy(alpha = (1f - burstProgress) * 0.55f),
                    radius = size.minDimension * (0.22f + 0.30f * burstProgress),
                    style = Stroke(width = (1f - burstProgress) * 3.dp.toPx() + 0.5f)
                )
            }
        }
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (isFavorite) "Премахни от любими" else "Запази в любими",
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    scaleX = heartScale.value
                    scaleY = heartScale.value
                }
        )
    }
}

/* ───────────────────────── Avatar ───────────────────────── */

private val AvatarTints = listOf(
    Navy100 to Navy800,
    Teal100 to Teal900,
    Orange100 to Orange900,
    Success100 to Success700,
    Warning100 to Warning700,
    Sand200 to Graphite
)

/** Initials on a tint picked from the name (stable per person); photo on top when there is one. */
@Composable
fun UserAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    photoUrl: String? = null,
    tint: Pair<Color, Color>? = null
) {
    val (bg, fg) = tint ?: AvatarTints[(name.trim().hashCode() and Int.MAX_VALUE) % AvatarTints.size]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialsOf(name),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).coerceIn(10f, 30f).sp
            ),
            color = fg,
            maxLines = 1
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/* ───────────────────────── Loading ───────────────────────── */

/**
 * Shimmer sweep for skeletons. The animated value is read only while drawing, so a screen
 * full of placeholders redraws without recomposing. Flat tone when animations are off.
 */
@Composable
fun Modifier.shimmer(shape: Shape = RoundedCornerShape(Radius.sm)): Modifier {
    val base = MaterialTheme.extended.shimmerBase
    val highlight = MaterialTheme.extended.shimmerHighlight
    if (LocalReducedMotion.current) return this.clip(shape).background(base)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmer_progress"
    )
    return this
        .clip(shape)
        .drawBehind {
            drawRect(base)
            val span = size.width.coerceAtLeast(1f)
            val x = -span + progress.value * span * 3f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(x, 0f),
                    end = Offset(x + span, size.height * 0.4f)
                )
            )
        }
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.sm)
) {
    Box(modifier = modifier.shimmer(shape))
}

/* ───────────────────────── Feedback ───────────────────────── */

/** Inline note for validation errors and notices; announced politely by screen readers. */
@Composable
fun InlineMessage(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Danger,
    icon: ImageVector = if (tone == PillTone.Danger) Icons.Rounded.ErrorOutline else Icons.Rounded.Info
) {
    val (bg, fg) = pillColors(tone)
    Surface(
        shape = RoundedCornerShape(Radius.sm),
        color = bg,
        contentColor = fg,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Empty state that explains what will appear here and offers the next step. */
@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    art: (@Composable (Modifier) -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTag: String? = null,
    actionIcon: ImageVector? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xl, vertical = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (art != null) {
            art(Modifier.size(132.dp))
            Spacer(modifier = Modifier.height(Space.md))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(Space.lg))
            AppButton(
                text = actionLabel,
                onClick = onAction,
                leadingIcon = actionIcon,
                height = ControlHeight.medium,
                modifier = Modifier.tagIf(actionTag)
            )
        }
    }
}

/* ───────────────────────── Inputs ───────────────────────── */

/** Search input: pill-shaped, search key on the keyboard, animated clear button. */
@Composable
fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Услуга, майстор или умение…",
    onClear: () -> Unit = { onValueChange("") },
    onSearch: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit = {},
    inputTag: String? = null,
    clearTag: String? = null
) {
    val focusManager = LocalFocusManager.current
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.primary)
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(tween(Motion.FAST)) + scaleIn(initialScale = 0.6f),
                exit = fadeOut(tween(Motion.INSTANT)) + scaleOut(targetScale = 0.6f)
            ) {
                IconButton(onClick = onClear, modifier = Modifier.tagIf(clearTag)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Изчисти търсенето")
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            onSearch()
            focusManager.clearFocus()
        }),
        shape = RoundedCornerShape(Radius.md),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surfaceContainerLowest,
            unfocusedContainerColor = scheme.surfaceContainerLowest,
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = Sand400,
            cursorColor = scheme.primary
        ),
        modifier = modifier
            .fillMaxWidth()
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .onFocusChanged { onFocusChange(it.isFocused) }
            .tagIf(inputTag)
    )
}

/** Tappable search bar that opens the search screen (no keyboard on Home). */
@Composable
fun SearchLauncher(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Какво търсите днес?",
    tag: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, Sand400),
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .tagIf(tag)
            .semantics { contentDescription = "Търсене: $placeholder" }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(Radius.sm),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/* ───────────────────────── Steps & misc ───────────────────────── */

/** Segmented progress for multi-step flows; announces "Стъпка X от N". */
@Composable
fun StepProgress(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo((current + 1).toFloat(), 1f..total.toFloat().coerceAtLeast(1f))
                contentDescription = "Стъпка ${current + 1} от $total"
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(total) { index ->
            val fill by animateFloatAsState(
                targetValue = if (index <= current) 1f else 0f,
                animationSpec = tween(Motion.EMPHASIZED, easing = Motion.EmphasizedDecelerate),
                label = "step_fill_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(Radius.pill))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill)
                        .background(
                            if (index < current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

/** Icon + label/value row used for details such as location and delivery time. */
@Composable
fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBackground: Color = MaterialTheme.extended.offerContainer
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radius.sm))
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(Space.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Large success check used after publishing / sending; scales in once. */
@Composable
fun SuccessBadge(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val reduced = LocalReducedMotion.current
    val scale = remember { Animatable(if (reduced) 1f else 0.4f) }
    LaunchedEffect(Unit) {
        if (!reduced) scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
    }
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(CircleShape)
            .background(MaterialTheme.extended.successContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.extended.success,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

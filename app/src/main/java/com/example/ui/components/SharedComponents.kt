package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.remote.BULGARIAN_CITIES as CATALOG_CITIES
import com.example.data.remote.ListingStatus
import com.example.data.remote.ListingType
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserRatingSummary
import com.example.data.remote.citiesDisplayText
import com.example.data.remote.formatDaysFull
import com.example.data.remote.resolvedListingStatus
import com.example.data.remote.resolvedSubcategories
import com.example.ui.ListingTypeFilter
import com.example.ui.theme.ControlHeight
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MediaRatio
import com.example.ui.theme.Motion
import com.example.ui.theme.Radius
import com.example.ui.theme.Space
import com.example.ui.theme.extended

val BULGARIAN_CITIES: List<String> = CATALOG_CITIES

fun categoryIcon(category: ServiceCategory): ImageVector = when (category) {
    ServiceCategory.CONSTRUCTION -> Icons.Rounded.Construction
    ServiceCategory.PLUMBING_ELECTRIC -> Icons.Rounded.ElectricalServices
    ServiceCategory.REPAIRS_APPLIANCES -> Icons.Rounded.Build
    ServiceCategory.HOME_CLEANING -> Icons.Rounded.CleaningServices
    ServiceCategory.GARDEN_LANDSCAPING -> Icons.Rounded.Park
    ServiceCategory.AUTO_MOVING -> Icons.Rounded.LocalShipping
    ServiceCategory.DELIVERY_TRANSPORT -> Icons.Rounded.LocalShipping
    ServiceCategory.PROGRAMMING -> Icons.Rounded.Code
    ServiceCategory.DESIGN -> Icons.Rounded.DesignServices
    ServiceCategory.MARKETING -> Icons.Rounded.Campaign
    ServiceCategory.COPYWRITING -> Icons.Rounded.EditNote
    ServiceCategory.TUTORING -> Icons.AutoMirrored.Rounded.MenuBook
    ServiceCategory.BEAUTY_WELLNESS -> Icons.Rounded.Spa
    ServiceCategory.EVENTS_CATERING -> Icons.Rounded.Celebration
    ServiceCategory.ACCOUNTING_LEGAL -> Icons.Rounded.AccountBalance
    ServiceCategory.CHILDCARE_ELDERCARE -> Icons.Rounded.FamilyRestroom
    ServiceCategory.PETS -> Icons.Rounded.Pets
    ServiceCategory.OTHER -> Icons.Rounded.Handyman
}

@Composable
fun categoryAccentColor(category: ServiceCategory): Color = MaterialTheme.colorScheme.primary

@Composable
fun categorySecondaryColor(category: ServiceCategory): Color = MaterialTheme.colorScheme.secondary

fun formatDays(days: Int): String = formatDaysFull(days)

fun sanitizeDialNumber(raw: String): String =
    raw.trim().filter { it.isDigit() || it == '+' }

fun dialPhoneNumber(context: Context, rawPhone: String): Boolean {
    val clean = sanitizeDialNumber(rawPhone)
    if (clean.count { it.isDigit() } < 3) return false
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/** Opens a web page, map or other link in another app. False when no app can open it. */
fun openLink(context: Context, link: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

const val SUPPORT_EMAIL = "bonchodonchev33@gmail.com"

/**
 * Opens the user's email app pre-addressed to [SUPPORT_EMAIL] with app version and device info.
 * Returns false if no email client is available on the device.
 */
fun reportBugByEmail(context: Context): Boolean {
    val subject = "Сигнал за грешка — УслугиБГ (v${BuildConfig.VERSION_NAME})"
    val body = buildString {
        appendLine("Здравейте,")
        appendLine()
        appendLine("Открих следния проблем / грешка в приложението:")
        appendLine()
        appendLine("— Версия: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("— Устройство: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
    }
    val mailtoUri = Uri.parse(
        "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
    )
    val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

/**
 * Matching card for reporting a bug from Home or other feed screens without altering the layout.
 */
@Composable
fun ReportBugCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "home_report_bug_btn"
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(Radius.md))
                    .background(MaterialTheme.extended.highlightContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.extended.highlight,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Открихте грешка?", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Споделете проблема с нас директно на $SUPPORT_EMAIL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                AppOutlinedButton(
                    text = "Съобщи за грешка",
                    onClick = onClick,
                    leadingIcon = Icons.Rounded.BugReport,
                    height = ControlHeight.medium,
                    modifier = Modifier.testTag(tag)
                )
            }
        }
    }
}

/** Shown when no email app is configured on the device so the user can still copy the address. */
@Composable
fun ReportBugFallbackDialog(
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        icon = {
            Icon(
                imageVector = Icons.Rounded.BugReport,
                contentDescription = null,
                tint = MaterialTheme.extended.highlight
            )
        },
        title = { Text("Съобщи за грешка") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "На това устройство няма настроено приложение за имейл. Изпратете описанието на проблема на:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = SUPPORT_EMAIL,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (copied) {
                    Text(
                        text = "Имейл адресът е копиран.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.extended.success
                    )
                }
            }
        },
        confirmButton = {
            AppButton(
                text = if (copied) "Копирано" else "Копирай имейл",
                onClick = {
                    clipboard.setText(AnnotatedString(SUPPORT_EMAIL))
                    copied = true
                },
                leadingIcon = Icons.Rounded.ContentCopy,
                height = ControlHeight.medium,
                modifier = Modifier.testTag("report_bug_copy_email_btn")
            )
        },
        dismissButton = {
            AppTextButton(text = "Затвори", onClick = onDismiss)
        }
    )
}

/* ───────────────────────── Status & type ───────────────────────── */

/** Listing status as a pill. Colour and icon both carry the state, so it never relies on colour alone. */
@Composable
fun ListingStatusBadge(
    status: ListingStatus,
    modifier: Modifier = Modifier
) {
    val (tone, icon) = when (status) {
        ListingStatus.ACTIVE -> PillTone.Success to Icons.Rounded.RadioButtonChecked
        ListingStatus.IN_PROGRESS -> PillTone.Highlight to Icons.Rounded.Autorenew
        ListingStatus.COMPLETED -> PillTone.Primary to Icons.Rounded.TaskAlt
        ListingStatus.PAUSED -> PillTone.Neutral to Icons.Rounded.PauseCircle
    }
    StatusPill(text = status.displayName, tone = tone, icon = icon, compact = true, modifier = modifier)
}

/**
 * The owner's status switch for one listing: the four statuses side by side in one line, the
 * current one raised on white in its own colour. Each segment is a radio button for TalkBack and
 * is tagged [tagPrefix] plus the status name, so it can be tapped directly.
 */
@Composable
fun ListingStatusSelector(
    current: ListingStatus,
    onSelect: (ListingStatus) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ListingStatus.entries.forEach { option ->
                val isSelected = option == current
                val accent = when (option) {
                    ListingStatus.ACTIVE -> MaterialTheme.extended.success
                    ListingStatus.IN_PROGRESS -> MaterialTheme.extended.warning
                    ListingStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                    ListingStatus.PAUSED -> MaterialTheme.colorScheme.onSurface
                }
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                    animationSpec = tween(Motion.FAST),
                    label = "status_bg_${option.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(Motion.FAST),
                    label = "status_fg_${option.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 40.dp)
                        .shadow(if (isSelected) 1.dp else 0.dp, RoundedCornerShape(Radius.sm))
                        .clip(RoundedCornerShape(Radius.sm))
                        .background(bg)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { if (!isSelected) onSelect(option) }
                        )
                        .testTag("$tagPrefix${option.name}")
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = fg,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** "Предлагам" / "Търся" / "Фирма" marker. On photos it sits on a white chip for legibility. */
@Composable
fun ListingTypePill(
    listingType: ListingType,
    modifier: Modifier = Modifier,
    onImage: Boolean = false
) {
    val tone = when {
        listingType == ListingType.REQUEST -> PillTone.Request
        onImage -> PillTone.OnImage
        listingType == ListingType.COMPANY -> PillTone.Highlight
        else -> PillTone.Primary
    }
    val icon = when (listingType) {
        ListingType.REQUEST -> Icons.Rounded.PersonSearch
        ListingType.COMPANY -> Icons.Rounded.Storefront
        ListingType.OFFER -> Icons.Rounded.WorkOutline
    }
    StatusPill(
        text = listingType.shortTabLabel,
        tone = tone,
        icon = icon,
        compact = true,
        modifier = modifier
    )
}

/**
 * Segmented control for All / Offers / Requests / Companies. The white thumb slides between options;
 * each option is a real tab for TalkBack and keeps its original test tag.
 */
@Composable
fun ListingTypeSegmentedFilter(
    selected: ListingTypeFilter,
    onSelect: (ListingTypeFilter) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val options = ListingTypeFilter.entries
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val inner = maxWidth - 8.dp
        val segment = inner / options.size
        val showIcons = options.size <= 3 && maxWidth >= 360.dp
        val compactLabel = options.size >= 4 && maxWidth < 400.dp
        val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
        val reduced = LocalReducedMotion.current
        val thumbOffset by animateDpAsState(
            targetValue = segment * selectedIndex,
            animationSpec = if (reduced) snap() else tween(Motion.STANDARD, easing = Motion.Standard),
            label = "segment_thumb"
        )
        Surface(
            shape = RoundedCornerShape(Radius.md),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(4.dp)) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                        .width(segment)
                        .height(ControlHeight.medium)
                        .shadow(1.dp, RoundedCornerShape(Radius.sm))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(Radius.sm))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ControlHeight.medium)
                        .selectableGroup()
                ) {
                    options.forEach { option ->
                        val isSelected = option == selected
                        val optionColor = when (option) {
                            ListingTypeFilter.REQUEST -> MaterialTheme.colorScheme.secondary
                            ListingTypeFilter.COMPANY -> MaterialTheme.extended.highlight
                            else -> accentColor
                        }
                        val fg by animateColorAsState(
                            targetValue = if (isSelected) optionColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(Motion.FAST),
                            label = "segment_fg_${option.name}"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(Radius.sm))
                                .selectable(
                                    selected = isSelected,
                                    onClick = { onSelect(option) },
                                    role = Role.Tab
                                )
                                .padding(horizontal = 4.dp)
                                .testTag("listing_type_filter_${option.name}"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showIcons) {
                                Icon(
                                    imageVector = when (option) {
                                        ListingTypeFilter.ALL -> Icons.Rounded.Apps
                                        ListingTypeFilter.OFFER -> Icons.Rounded.WorkOutline
                                        ListingTypeFilter.REQUEST -> Icons.Rounded.PersonSearch
                                        ListingTypeFilter.COMPANY -> Icons.Rounded.Storefront
                                    },
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = option.label,
                                style = (if (compactLabel) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SellerAvatar(
    name: String,
    modifier: Modifier = Modifier,
    sizeDp: Int = 38,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val tint = if (accentColor == MaterialTheme.colorScheme.primary) null else accentColor.copy(alpha = 0.14f) to accentColor
    UserAvatar(name = name, size = sizeDp.dp, modifier = modifier, tint = tint)
}

/* ───────────────────────── Listing cards ───────────────────────── */

private fun ServiceListing.categoryLine(): String {
    val category = ServiceCategory.fromKey(this.category)
    val subs = resolvedSubcategories().filter { it != category.displayName }
    return when {
        subs.isEmpty() -> category.displayName
        subs.size == 1 -> "${category.shortName} · ${subs.first()}"
        else -> "${category.shortName} · ${subs.first()} +${subs.size - 1}"
    }
}

private fun ServiceListing.deadlineText(isRequest: Boolean): String = when {
    basicDays <= 0 -> "Срок по договорка"
    isRequest -> "Желан срок: ${formatDaysFull(basicDays)}"
    else -> "Срок: ${formatDaysFull(basicDays)}"
}

/** Price, or a plain note when an old listing has none. Requests read as a budget. */
@Composable
fun ListingPrice(
    service: ServiceListing,
    modifier: Modifier = Modifier,
    large: Boolean = false
) {
    if (service.basicPriceBgn <= 0) {
        Text(
            text = "Цена по договаряне",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    PriceLabel(
        amountEur = service.basicPriceBgn,
        unit = service.priceUnitShort(),
        prefix = if (service.isRequestListing()) "Бюджет" else null,
        large = large,
        modifier = modifier
    )
}

/** Photo, or a varied category/trade cover photo when the listing has no uploaded photos. */
@Composable
fun ListingCover(
    service: ServiceListing,
    modifier: Modifier = Modifier
) {
    val cover = service.coverImage()
    if (cover != null) {
        Base64Photo(encoded = cover, contentDescription = null, modifier = modifier)
    } else {
        val hint = "${service.title} ${service.companyName} ${service.customCategory} ${service.resolvedSubcategories().joinToString(" ")}"
        CategoryCover(
            category = ServiceCategory.fromKey(service.category),
            modifier = modifier,
            seedKey = service.id,
            textHint = hint,
            isBusiness = service.isCompanyListing()
        )
    }
}

@Composable
internal fun MetaItem(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The main listing card, read top to bottom in the order people decide: photo, what kind of
 * work it is and when it was posted, the title, where and how soon, then who offers it and for
 * how much. A rating appears only when real reviews back it; with none, the provider's own
 * headline (if any) takes that line instead.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceListingCard(
    service: ServiceListing,
    isFavorite: Boolean,
    isOwnListing: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    ownerRating: UserRatingSummary? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    showStatusBadge: Boolean = false,
    isSponsored: Boolean = false,
    ownerFooterSlot: (@Composable () -> Unit)? = null
) {
    val listingType = ListingType.fromKey(service.listingType)
    val isRequest = listingType == ListingType.REQUEST
    val status = service.resolvedListingStatus()
    val interaction = remember { MutableInteractionSource() }
    val posted = formatRelativeTime(service.createdAt?.toDate())

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .testTag("service_card_${service.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .coverAspect()
                    .clipToBounds()
            ) {
                ListingCover(service = service, modifier = Modifier.fillMaxSize())
                FlowRow(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 12.dp, end = 60.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ListingTypePill(listingType = listingType, onImage = true)
                    if (isSponsored && !service.hiddenByModerator) {
                        StatusPill(
                            text = "Спонсорирано",
                            tone = PillTone.Highlight,
                            icon = Icons.Rounded.Campaign,
                            compact = true
                        )
                    }
                    if (service.hiddenByModerator) {
                        HiddenListingBadge()
                    } else if (showStatusBadge || status != ListingStatus.ACTIVE) {
                        ListingStatusBadge(status = status)
                    }
                }
                FavoriteToggle(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite,
                    onImage = true,
                    tag = "favorite_btn_${service.id}",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                )
                if (service.galleryImages.size > 1) {
                    StatusPill(
                        text = "${service.galleryImages.size} снимки",
                        tone = PillTone.OnImage,
                        icon = Icons.Rounded.PhotoLibrary,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = service.categoryLine(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isRequest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (posted.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = posted,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val locationText = if (service.isCompanyListing() && service.companyAddress.isNotBlank()) {
                        "${service.citiesDisplayText()} · ${service.companyAddress}"
                    } else {
                        service.citiesDisplayText()
                    }
                    MetaItem(
                        icon = Icons.Rounded.LocationOn,
                        text = locationText,
                        maxLines = 2
                    )
                    if (service.isCompanyListing() && service.companyWebsite.isNotBlank()) {
                        MetaItem(icon = Icons.Rounded.Language, text = "Уебсайт")
                    } else {
                        MetaItem(icon = Icons.Rounded.Schedule, text = service.deadlineText(isRequest))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val authorDisplay = service.displayAuthorName()
                    UserAvatar(name = authorDisplay, size = 36.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = authorDisplay,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val reviewCount = ownerRating?.reviewCount ?: 0
                        when {
                            isOwnListing -> Text(
                                text = "Моя обява",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = accentColor
                            )
                            reviewCount > 0 -> RatingInline(
                                average = ownerRating?.averageRating ?: 0.0,
                                count = reviewCount
                            )
                            service.ownerTitle.isNotBlank() -> Text(
                                text = service.ownerTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ListingPrice(service = service)
                }
                if (ownerFooterSlot != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(4.dp))
                    ownerFooterSlot()
                }
            }
        }
    }
}

/**
 * Narrow card for horizontal carousels on Home. Width comes from the caller. The title keeps
 * two lines' room so the cards in one row line up.
 */
@Composable
fun ServiceCardCompact(
    service: ServiceListing,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    ownerRating: UserRatingSummary? = null,
    isSponsored: Boolean = false,
    tag: String? = null
) {
    val listingType = ListingType.fromKey(service.listingType)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.lg),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = modifier
            .pressScale(interaction, 0.98f)
            .tagIf(tag)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .coverAspect()
                    .clipToBounds()
            ) {
                ListingCover(service = service, modifier = Modifier.fillMaxSize())
                if (isSponsored) {
                    StatusPill(
                        text = "Спонсорирано",
                        tone = PillTone.Highlight,
                        icon = Icons.Rounded.Campaign,
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                } else if (listingType == ListingType.REQUEST || listingType == ListingType.COMPANY) {
                    ListingTypePill(
                        listingType = listingType,
                        onImage = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                } else {
                    val category = ServiceCategory.fromKey(service.category)
                    StatusPill(
                        text = category.shortName,
                        tone = PillTone.OnImage,
                        icon = categoryIcon(category),
                        compact = true,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    )
                }
                FavoriteToggle(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite,
                    onImage = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
                Text(
                    text = service.categoryLine(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                MetaItem(icon = Icons.Rounded.LocationOn, text = service.citiesDisplayText(), maxLines = 2)
                Spacer(modifier = Modifier.height(10.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val authorDisplay = service.displayAuthorName()
                    UserAvatar(name = authorDisplay, size = 24.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = authorDisplay,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (ownerRating != null && ownerRating.reviewCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        RatingInline(average = ownerRating.averageRating, count = ownerRating.reviewCount)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                ListingPrice(service = service)
            }
        }
    }
}

/** Dense row for lists of requests and recent activity: thumbnail, title, place, price. */
@Composable
fun ServiceRowCard(
    service: ServiceListing,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val category = ServiceCategory.fromKey(service.category)
    val interaction = remember { MutableInteractionSource() }
    val posted = formatRelativeTime(service.createdAt?.toDate())
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.md),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.extended.cardBorder),
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.985f)
            .tagIf(tag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cover = service.coverImage()
            if (cover != null) {
                Base64Photo(
                    encoded = cover,
                    contentDescription = null,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(Radius.sm))
                )
            } else {
                CategoryEmblem(
                    category = category,
                    modifier = Modifier.size(72.dp),
                    seedKey = service.id,
                    textHint = "${service.title} ${service.companyName} ${service.customCategory} ${service.resolvedSubcategories().joinToString(" ")}",
                    isBusiness = service.isCompanyListing()
                )
            }
            Spacer(modifier = Modifier.width(Space.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOf(service.citiesDisplayText(), posted).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                ListingPrice(service = service)
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

/**
 * Portfolio photos in two columns; an odd last photo spans the full width. At most [maxVisible]
 * show here and the last of them says how many more there are; every photo opens the viewer,
 * where all of them can be swiped through.
 */
@Composable
fun PortfolioGrid(
    images: List<String>,
    onOpen: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
    maxVisible: Int = 6
) {
    val visible = images.take(maxVisible)
    val hidden = images.size - visible.size
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        visible.indices.chunked(2).forEach { rowIndices ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowIndices.forEach { idx ->
                    val single = rowIndices.size == 1
                    val showsMore = hidden > 0 && idx == visible.lastIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(if (single) 2f else 1f)
                            .clip(RoundedCornerShape(Radius.sm))
                            .clickable(onClickLabel = "Отвори снимката") { onOpen(idx) }
                            .testTag("$tagPrefix$idx")
                    ) {
                        Base64Photo(
                            encoded = visible[idx],
                            contentDescription = "Портфолио снимка ${idx + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (showsMore) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.48f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+$hidden",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ───────────────────────── States ───────────────────────── */

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        EmptyState(
            title = title,
            subtitle = subtitle,
            actionLabel = actionLabel,
            onAction = onAction,
            art = { artModifier ->
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            }
        )
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    InlineMessage(text = message, tone = PillTone.Danger, icon = Icons.Rounded.ErrorOutline, modifier = modifier)
}

@Composable
fun GoogleSignInActionButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    label: String = "Вход с Google"
) {
    if (outlined) {
        Surface(
            onClick = onClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(Radius.md),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = modifier
                .height(ControlHeight.large)
                .testTag("google_signin_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Space.lg),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    } else {
        AppButton(
            text = label,
            onClick = onClick,
            loading = isLoading,
            leadingIcon = Icons.Rounded.AccountCircle,
            modifier = modifier.testTag("google_signin_button")
        )
    }
}

/** Keeps a 16:10 box for media that has not loaded yet; avoids layout jumps. */
fun Modifier.coverAspect(): Modifier = this.aspectRatio(MediaRatio.COVER)

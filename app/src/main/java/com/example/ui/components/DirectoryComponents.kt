package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRank
import com.example.data.directory.ListingOrigin
import com.example.data.directory.ListingProvenance
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCategory
import com.example.ui.BusinessItem
import com.example.ui.theme.Radius
import com.example.ui.theme.extended
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DAY_MS = 86_400_000L

/** "14 декември 2026" for a day counted from 1970-01-01. */
fun formatEpochDay(day: Long): String =
    SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("bg-BG"))
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(day * DAY_MS))

fun formatListingDate(date: Date): String =
    SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("bg-BG")).format(date)

private fun verificationTone(level: VerificationLevel): PillTone = when (level) {
    VerificationLevel.UNVERIFIED -> PillTone.Neutral
    VerificationLevel.SOURCE_CHECKED -> PillTone.Primary
    VerificationLevel.OWNER_VERIFIED -> PillTone.Success
}

internal fun originLabel(origin: ListingOrigin): String = when (origin) {
    ListingOrigin.MARKETPLACE_USER -> "Обява от потребител"
    ListingOrigin.DIRECTORY_IMPORTED -> "Публичен запис"
    ListingOrigin.DIRECTORY_CLAIMED -> "Профил на фирмата"
}

/**
 * Where a listing's information comes from, how far it has been checked and when. Shown on
 * every listing page so marketplace offers, catalogue businesses and claimed profiles are
 * never confused with each other.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProvenanceCard(
    provenance: ListingProvenance,
    modifier: Modifier = Modifier,
    dateLine: String? = null,
    /** Further facts about the record, one per line: licence, collection date and the like. */
    facts: List<String> = emptyList(),
    onOpenSource: ((String) -> Unit)? = null
) {
    AppCard(modifier = modifier.testTag("provenance_card")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (provenance.origin) {
                        ListingOrigin.MARKETPLACE_USER -> Icons.Rounded.Info
                        ListingOrigin.DIRECTORY_IMPORTED -> Icons.Rounded.Storefront
                        ListingOrigin.DIRECTORY_CLAIMED -> Icons.Rounded.Verified
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = provenance.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(text = originLabel(provenance.origin), compact = true)
                StatusPill(
                    text = provenance.verification.label,
                    tone = verificationTone(provenance.verification),
                    compact = true,
                    modifier = Modifier.testTag("provenance_verification")
                )
            }
            Text(
                text = provenance.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (provenance.sourceName.isNotBlank()) {
                Text(
                    text = "Източник: ${provenance.sourceName}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("provenance_source")
                )
            }
            if (provenance.attribution.isNotBlank()) {
                Text(
                    text = provenance.attribution,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("provenance_attribution")
                )
            }
            val checked = provenance.lastVerifiedOnDay?.let { "Последна проверка: ${formatEpochDay(it)}" }
            val lines = facts + listOfNotNull(dateLine, checked)
            if (lines.isNotEmpty()) {
                Text(
                    text = lines.joinToString("\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (provenance.sourceUrl.isNotBlank() && onOpenSource != null) {
                AppTextButton(
                    text = "Отвори източника",
                    onClick = { onOpenSource(provenance.sourceUrl) },
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    modifier = Modifier
                        .flushStart()
                        .testTag("provenance_open_source")
                )
            }
        }
    }
}

/** Lines a text button's label (or its icon) up with the text above it. */
internal fun Modifier.flushStart(): Modifier = offset(x = (-11).dp)

val DirectoryBadge.icon: ImageVector
    get() = when (this) {
        DirectoryBadge.TRUSTED -> Icons.Rounded.VerifiedUser
        DirectoryBadge.VERIFIED -> Icons.Rounded.CheckCircle
        DirectoryBadge.APPROVED -> Icons.Rounded.Star
    }

/**
 * The same mark everywhere: ★ APPROVED is light, because it is about the data; the shield of TRUSTED
 * is filled, because it is about the people and has to be earned. A screen reader adds what it means.
 */
@Composable
fun DirectoryBadgePill(badge: DirectoryBadge, modifier: Modifier = Modifier, compact: Boolean = true) {
    val (container, content) = when (badge) {
        DirectoryBadge.TRUSTED -> MaterialTheme.extended.success to MaterialTheme.extended.onSuccess
        DirectoryBadge.VERIFIED -> pillColors(PillTone.Success)
        DirectoryBadge.APPROVED -> pillColors(PillTone.Primary)
    }
    Surface(
        shape = RoundedCornerShape(Radius.pill),
        color = container,
        contentColor = content,
        modifier = modifier
            .testTag("badge_${badge.name}")
            .semantics { contentDescription = "Знак ${badge.label}: ${badge.brief}" }
    ) {
        Row(
            modifier = Modifier
                .padding(start = if (compact) 6.dp else 8.dp, end = if (compact) 8.dp else 10.dp, top = if (compact) 3.dp else 5.dp, bottom = if (compact) 3.dp else 5.dp)
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(badge.icon, contentDescription = null, modifier = Modifier.size(if (compact) 14.dp else 16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = badge.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private class MedalColors(val disc: Color, val rim: Color, val digit: Color)

/** Gold, silver, bronze. Kept here: no other part of the app may use them. */
private fun medalColors(place: Int): MedalColors = when (place) {
    1 -> MedalColors(Color(0xFFFFD76A), Color(0xFFC98A12), Color(0xFF5C3B00))
    2 -> MedalColors(Color(0xFFE4E8EE), Color(0xFF8C95A3), Color(0xFF2F3744))
    else -> MedalColors(Color(0xFFF0BE95), Color(0xFFA8622B), Color(0xFF5A2A08))
}

/** A medal on its ribbon with the number of the place, for the first three of a group and nobody else. */
@Composable
fun RankMedal(rank: DirectoryRank, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    val colors = medalColors(rank.place)
    val ribbon = MaterialTheme.colorScheme.primary
    val digitSize = with(LocalDensity.current) { (size * 0.40f).toSp() }
    Box(
        modifier = modifier
            .size(width = size * 0.82f, height = size)
            .testTag("medal_${rank.place}")
            .semantics { contentDescription = "${rank.label}: ${rank.group}" }
            .drawBehind {
                val radius = this.size.width / 2f
                val centre = Offset(radius, this.size.height - radius)
                val strap = this.size.width * 0.30f
                listOf(0.16f to 0.42f, 0.84f to 0.58f).forEach { (top, bottom) ->
                    drawLine(ribbon, Offset(this.size.width * top, 0f), Offset(this.size.width * bottom, centre.y), strap)
                }
                drawCircle(colors.rim, radius, centre)
                drawCircle(colors.disc, radius * 0.82f, centre)
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(modifier = Modifier.size(size * 0.82f).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Text(
                text = rank.place.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = digitSize, lineHeight = digitSize, fontWeight = FontWeight.Bold),
                color = colors.digit
            )
        }
    }
}

/** "Първо място, Електротехници" beside the medal. */
@Composable
private fun RankLine(rank: DirectoryRank, modifier: Modifier = Modifier) {
    Text(
        text = "${rank.label} · ${rank.group}",
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.extended.onHighlightContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** The medal, the place and what it is for, on the page of the business. */
@Composable
fun RankRow(rank: DirectoryRank, city: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        RankMedal(rank, size = 44.dp, modifier = Modifier.clearAndSetSemantics { testTag = "medal_${rank.place}" })
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = rank.label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "${rank.group} ${BulgarianLocations.inPlace(city)}, по отзивите в УслугиБГ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** "Автосервизи и ГТП, Гуми и вулканизация", or the category when no service is named. */
fun servicesLine(entry: DirectoryEntry): String =
    entry.professions.mapNotNull { DirectoryProfessions.byId(it)?.label }.joinToString(", ")
        .ifBlank { ServiceCategory.fromKey(entry.category).displayName }

fun placeLine(entry: DirectoryEntry): String {
    val district = entry.district.takeIf { it.isNotBlank() }?.let { BulgarianLocations.shortName(it) }
    return listOfNotNull(entry.city.takeIf { it.isNotBlank() }, district).joinToString(", ")
}

/**
 * A business in a list. It says at a glance what it does, where, and how it can be reached, which
 * marks it has earned, and whether it is only a public record.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessCard(
    item: BusinessItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entry
    AppCard(
        onClick = onClick,
        border = if (item.rank != null) {
            BorderStroke(1.5.dp, MaterialTheme.extended.highlight)
        } else {
            BorderStroke(1.dp, MaterialTheme.extended.cardBorder)
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("business_card_${entry.id}")
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            EmblemWithMedal(entry, item.rank, 52.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (item.rank != null) RankLine(item.rank, Modifier.padding(bottom = 3.dp))
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = servicesLine(entry),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetaItem(icon = Icons.Rounded.LocationOn, text = placeLine(entry))
                    if (entry.phone != null) MetaItem(icon = Icons.Rounded.Call, text = "Телефон")
                    if (entry.website.isNotBlank()) MetaItem(icon = Icons.Rounded.Language, text = "Сайт")
                }
                Spacer(modifier = Modifier.height(12.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val centred = Modifier.align(Alignment.CenterVertically)
                    item.badges.onCards().forEach { DirectoryBadgePill(it, centred) }
                    if (entry.origin == ListingOrigin.DIRECTORY_IMPORTED) {
                        MetaItem(icon = Icons.Rounded.Storefront, text = originLabel(entry.origin), modifier = centred)
                    }
                    if (item.reviews.count > 0) RatingInline(item.reviews.average, item.reviews.count, centred)
                }
            }
        }
    }
}

/** The same business in a row that scrolls sideways, visually aligned with ServiceCardCompact. */
@Composable
fun BusinessCardCompact(
    item: BusinessItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = item.entry
    val category = ServiceCategory.fromKey(entry.category)
    val hint = "${entry.name} ${servicesLine(entry)}"
    AppCard(
        onClick = onClick,
        border = BorderStroke(
            if (item.rank != null) 1.5.dp else 1.dp,
            if (item.rank != null) MaterialTheme.extended.highlight else MaterialTheme.extended.cardBorder
        ),
        modifier = modifier.testTag("home_business_${entry.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .coverAspect()
                    .clipToBounds()
            ) {
                CategoryCover(
                    category = category,
                    modifier = Modifier.fillMaxSize(),
                    seedKey = entry.id,
                    textHint = hint,
                    isBusiness = true
                )
                item.badges.onCards().firstOrNull { it != DirectoryBadge.APPROVED }?.let { badge ->
                    DirectoryBadgePill(
                        badge = badge,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                }
                if (item.rank != null) {
                    RankMedal(
                        rank = item.rank,
                        size = 32.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
                StatusPill(
                    text = category.shortName,
                    tone = PillTone.OnImage,
                    icon = categoryIcon(category),
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp, end = 48.dp)
                )
                UserAvatar(
                    name = entry.name,
                    size = 28.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
                Text(
                    text = servicesLine(entry),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                MetaItem(icon = Icons.Rounded.LocationOn, text = placeLine(entry), maxLines = 2)
                Spacer(modifier = Modifier.height(10.dp))
                HairlineDivider()
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (DirectoryBadge.APPROVED in item.badges) {
                        DirectoryBadgePill(DirectoryBadge.APPROVED)
                    } else {
                        MetaItem(icon = Icons.Rounded.Storefront, text = originLabel(entry.origin))
                    }
                    if (item.reviews.count > 0) {
                        Spacer(modifier = Modifier.weight(1f))
                        RatingInline(average = item.reviews.average, count = item.reviews.count)
                    }
                }
            }
        }
    }
}

/** TRUSTED already says that the owner is verified, so a card does not say it twice. */
private fun List<DirectoryBadge>.onCards(): List<DirectoryBadge> =
    if (DirectoryBadge.TRUSTED in this) filter { it != DirectoryBadge.VERIFIED } else this

/** The picture of the service, with the medal on its corner when the business is among the first three. */
@Composable
private fun EmblemWithMedal(entry: DirectoryEntry, rank: DirectoryRank?, size: Dp) {
    Box {
        CategoryEmblem(
            category = ServiceCategory.fromKey(entry.category),
            modifier = Modifier.size(size),
            seedKey = entry.id,
            textHint = "${entry.name} ${servicesLine(entry)}",
            isBusiness = true
        )
        if (rank != null) RankMedal(rank, modifier = Modifier.align(Alignment.BottomEnd).offset(x = 8.dp, y = 8.dp), size = 34.dp)
    }
}

/** Placeholder with the same shape as [BusinessCard]. */
@Composable
fun BusinessCardSkeleton(modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp)) {
            SkeletonBlock(modifier = Modifier.size(52.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.82f).height(18.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.56f).height(14.dp))
                SkeletonBlock(modifier = Modifier.fillMaxWidth(0.4f).height(14.dp))
            }
        }
    }
}

/** The line the data licence asks for. Shown wherever imported businesses are listed. */
@Composable
fun DirectoryAttribution(modifier: Modifier = Modifier) {
    Text(
        text = SourceRegistry.byId(SourceRegistry.OVERTURE_PLACES)?.attribution.orEmpty(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.testTag("directory_attribution")
    )
}

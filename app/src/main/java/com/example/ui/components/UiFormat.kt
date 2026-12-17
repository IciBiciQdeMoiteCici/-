package com.example.ui.components

import com.example.data.remote.ListingType
import com.example.data.remote.PricingType
import com.example.data.remote.ServiceListing
import com.example.data.remote.resolvedPricingType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/* Presentation-only formatting helpers. They read existing model fields and never change data. */

private val BgLocale: Locale = Locale.forLanguageTag("bg-BG")

/** "1 250 €": digits grouped with no-break spaces so an amount never wraps across lines. */
fun formatEuro(amount: Int): String {
    val grouped = amount.toString().reversed().chunked(3).joinToString(" ").reversed()
    return "$grouped €"
}

fun ServiceListing.isRequestListing(): Boolean =
    ListingType.fromKey(listingType) == ListingType.REQUEST

fun ServiceListing.isCompanyListing(): Boolean =
    ListingType.fromKey(listingType) == ListingType.COMPANY

fun ServiceListing.displayAuthorName(): String =
    companyName.trim().takeIf { isCompanyListing() && it.isNotBlank() }
        ?: ownerName.ifBlank { "Потребител" }

/** Short unit after a price: "/ час" for hourly listings, "общо" for a total price. */
fun ServiceListing.priceUnitShort(): String = when (resolvedPricingType()) {
    PricingType.HOURLY -> "/ час"
    PricingType.TOTAL -> "общо"
}

fun ServiceListing.coverImage(): String? = galleryImages.firstOrNull { it.isNotBlank() }

data class ServicePackage(
    val tierName: String,
    val title: String,
    val description: String,
    val priceEur: Int,
    val days: Int
)

/**
 * The three stored packages. [ServicePackage.tierName] values are exactly the ones the
 * order rules accept ("Базов", "Стандартен", "Премиум").
 */
fun ServiceListing.packages(): List<ServicePackage> = listOf(
    ServicePackage("Базов", basicTitle, basicDesc, basicPriceBgn, basicDays),
    ServicePackage("Стандартен", standardTitle, standardDesc, standardPriceBgn, standardDays),
    ServicePackage("Премиум", premiumTitle, premiumDesc, premiumPriceBgn, premiumDays)
)

/**
 * True only when the stored tiers really differ. Listings published with a single price
 * store the same values three times; those show one price, not a fake comparison.
 */
fun ServiceListing.hasDistinctPackages(): Boolean {
    if (isRequestListing()) return false
    if (standardPriceBgn <= 0 || premiumPriceBgn <= 0) return false
    val basic = Triple(basicPriceBgn, basicDays, basicDesc.trim())
    return Triple(standardPriceBgn, standardDays, standardDesc.trim()) != basic ||
        Triple(premiumPriceBgn, premiumDays, premiumDesc.trim()) != basic
}

fun initialsOf(name: String): String =
    name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "У" }

fun firstNameOf(displayName: String): String =
    displayName.trim().split(" ").firstOrNull { it.isNotBlank() }.orEmpty()

fun greetingFor(hourOfDay: Int): String = when (hourOfDay) {
    in 5..10 -> "Добро утро"
    in 11..17 -> "Добър ден"
    else -> "Добър вечер"
}

fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

/** Bulgarian count form: 1 обява / 5 обяви, 1 отзив / 3 отзива. */
fun countLabel(count: Int, one: String, many: String): String =
    "$count ${if (count == 1) one else many}"

fun formatRelativeTime(date: Date?, now: Long = System.currentTimeMillis()): String {
    if (date == null) return ""
    val diff = now - date.time
    if (diff < TimeUnit.MINUTES.toMillis(1)) return "току-що"
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 60 -> "преди $minutes мин"
        hours < 24 -> "преди $hours ч"
        days == 1L -> "вчера"
        days < 7 -> "преди $days дни"
        else -> SimpleDateFormat("d MMM yyyy", BgLocale).format(date)
    }
}

fun formatClock(date: Date?): String =
    date?.let { SimpleDateFormat("HH:mm", BgLocale).format(it) }.orEmpty()

fun isSameDay(a: Date, b: Date): Boolean {
    val ca = Calendar.getInstance().apply { time = a }
    val cb = Calendar.getInstance().apply { time = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

/** "Днес", "Вчера" or "12 март" — used for chat and notification day separators. */
fun formatDayHeader(date: Date, now: Date = Date()): String {
    if (isSameDay(date, now)) return "Днес"
    val yesterday = Calendar.getInstance().apply {
        time = now
        add(Calendar.DAY_OF_YEAR, -1)
    }.time
    if (isSameDay(date, yesterday)) return "Вчера"
    val sameYear = Calendar.getInstance().apply { time = date }.get(Calendar.YEAR) ==
        Calendar.getInstance().apply { time = now }.get(Calendar.YEAR)
    val pattern = if (sameYear) "d MMMM" else "d MMMM yyyy"
    return SimpleDateFormat(pattern, BgLocale).format(date)
}

/**
 * Formats a thread preview line cleanly, converting order completion system messages into
 * natural single-flow text without leading checkmarks or duplicated prefixes.
 */
fun formatThreadPreview(lastMessage: String, lastIsMine: Boolean, peerName: String): String {
    val clean = lastMessage.replace(Regex("\\s+"), " ").trim()
    if (clean.isBlank()) return ""
    val stripped = clean.removePrefix("✅").removePrefix("✓").trim()
    val peer = peerName.trim()
    return when {
        stripped.endsWith("потвърди изпълнението на услугата") -> {
            if (lastIsMine) {
                "Потвърдихте изпълнението на услугата"
            } else {
                val actor = peer.ifBlank { stripped.removeSuffix("потвърди изпълнението на услугата").trim() }
                if (actor.isNotBlank()) "$actor потвърди изпълнението на услугата" else "Изпълнението на услугата е потвърдено"
            }
        }
        stripped.endsWith("отбеляза: Свърших услугата") -> {
            if (lastIsMine) {
                "Отбелязахте услугата като изпълнена"
            } else {
                val actor = peer.ifBlank { stripped.substringBefore(" отбеляза:").trim() }
                if (actor.isNotBlank()) "$actor отбеляза услугата като изпълнена" else "Услугата е отбелязана като изпълнена"
            }
        }
        else -> if (lastIsMine) "Вие: $clean" else clean
    }
}


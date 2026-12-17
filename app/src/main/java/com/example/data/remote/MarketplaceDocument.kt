package com.example.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.QuerySnapshot

/** Times that the server has not set yet are estimated, so a new entry stands where it belongs. */
internal fun <T> DocumentSnapshot.read(entry: (id: String, data: Map<String, Any?>) -> T): T =
    entry(id, getData(ServerTimestampBehavior.ESTIMATE).orEmpty())

internal fun <T> QuerySnapshot.read(entry: (id: String, data: Map<String, Any?>) -> T): List<T> =
    documents.map { it.read(entry) }

/**
 * Reads what people have saved. Everybody's lists hold entries of other people, so every field is read
 * for itself: a value that is missing or of another kind counts as not given. A broken entry is shown
 * without it and can be opened, reported and deleted, and the rest of the list stays.
 */
object MarketplaceDocument {

    /** Twice as long as the longest text in the app. An endless one would slow down the whole list. */
    const val LONGEST_TEXT = 4_000

    private val plainId = Regex("[A-Za-z0-9_-]{1,128}")
    private val wholeNumbers = Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()

    fun profile(id: String, data: Map<String, Any?>) = UserProfile(
        id = id,
        userId = data.idOf("userId"),
        displayName = data.text("displayName"),
        headline = data.text("headline"),
        city = data.text("city"),
        bio = data.text("bio"),
        skills = data.texts("skills"),
        hourlyRateBgn = data.number("hourlyRateBgn"),
        phone = data.text("phone"),
        role = data.text("role", UserRole.BOTH.name),
        interestedCategories = data.texts("interestedCategories"),
        customServices = data.texts("customServices"),
        portfolioDescription = data.text("portfolioDescription"),
        portfolioImages = data.photos("portfolioImages"),
        onboardingCompleted = data.flag("onboardingCompleted"),
        photoUrl = data.text("photoUrl"),
        createdAt = data.time("createdAt"),
        updatedAt = data.time("updatedAt")
    )

    fun listing(id: String, data: Map<String, Any?>) = ServiceListing(
        id = id,
        ownerId = data.idOf("ownerId"),
        ownerName = data.text("ownerName"),
        ownerTitle = data.text("ownerTitle"),
        ownerCity = data.text("ownerCity"),
        ownerCities = data.texts("ownerCities"),
        ownerPhone = data.text("ownerPhone"),
        companyName = data.text("companyName"),
        companyAddress = data.text("companyAddress"),
        companyWebsite = data.text("companyWebsite"),
        workingHours = data.text("workingHours"),
        title = data.text("title"),
        listingType = data.text("listingType", ListingType.OFFER.name),
        category = data.text("category", ServiceCategory.CONSTRUCTION.name),
        subcategory = data.text("subcategory"),
        subcategories = data.texts("subcategories"),
        customCategory = data.text("customCategory"),
        pricingType = data.text("pricingType", PricingType.TOTAL.name),
        description = data.text("description"),
        tags = data.texts("tags"),
        galleryImages = data.photos("galleryImages"),
        basicTitle = data.text("basicTitle"),
        basicDesc = data.text("basicDesc"),
        basicPriceBgn = data.number("basicPriceBgn"),
        basicDays = data.number("basicDays"),
        standardTitle = data.text("standardTitle"),
        standardDesc = data.text("standardDesc"),
        standardPriceBgn = data.number("standardPriceBgn"),
        standardDays = data.number("standardDays"),
        premiumTitle = data.text("premiumTitle"),
        premiumDesc = data.text("premiumDesc"),
        premiumPriceBgn = data.number("premiumPriceBgn"),
        premiumDays = data.number("premiumDays"),
        active = data.flag("active", true),
        listingStatus = data.text("listingStatus", ListingStatus.ACTIVE.name),
        hiddenByModerator = data.flag("hiddenByModerator"),
        hiddenReason = data.text("hiddenReason"),
        rating = data.decimal("rating"),
        createdAt = data.time("createdAt"),
        updatedAt = data.time("updatedAt")
    )

    fun review(id: String, data: Map<String, Any?>) = Review(
        id = id,
        authorId = data.idOf("authorId"),
        authorName = data.text("authorName"),
        rating = data.number("rating", 5),
        comment = data.text("comment"),
        createdAt = data.time("createdAt")
    )

    fun profileReview(id: String, data: Map<String, Any?>) = ProfileReview(
        id = id,
        targetUserId = data.idOf("targetUserId"),
        authorId = data.idOf("authorId"),
        authorName = data.text("authorName"),
        rating = data.number("rating", 5),
        orderContext = data.text("orderContext"),
        comment = data.text("comment"),
        createdAt = data.time("createdAt"),
        updatedAt = data.time("updatedAt")
    )

    fun order(id: String, data: Map<String, Any?>) = Order(
        id = id,
        serviceId = data.idOf("serviceId"),
        serviceTitle = data.text("serviceTitle"),
        sellerId = data.idOf("sellerId"),
        sellerName = data.text("sellerName"),
        buyerId = data.idOf("buyerId"),
        buyerName = data.text("buyerName"),
        participantUids = data.idsOf("participantUids"),
        packageTier = data.text("packageTier", "Стандартен"),
        priceBgn = data.number("priceBgn"),
        deliveryDays = data.number("deliveryDays", 1),
        requirements = data.text("requirements"),
        status = data.text("status", OrderStatus.PENDING.name),
        reviewed = data.flag("reviewed"),
        createdAt = data.time("createdAt"),
        updatedAt = data.time("updatedAt")
    )

    fun thread(id: String, data: Map<String, Any?>) = ChatThread(
        id = id,
        participantUids = data.idsOf("participantUids"),
        participantNames = data.textsByKey("participantNames"),
        serviceTitle = data.text("serviceTitle"),
        lastMessage = data.text("lastMessage"),
        lastSenderId = data.idOf("lastSenderId"),
        readByUids = data.idsOf("readByUids"),
        completionRequestedBy = data.idOf("completionRequestedBy"),
        completionConfirmedBy = data.idsOf("completionConfirmedBy"),
        completionRatedByUids = data.idsOf("completionRatedByUids"),
        createdAt = data.time("createdAt"),
        updatedAt = data.time("updatedAt")
    )

    fun message(id: String, data: Map<String, Any?>) = ChatMessage(
        id = id,
        senderId = data.idOf("senderId"),
        senderName = data.text("senderName"),
        participantUids = data.idsOf("participantUids"),
        text = data.text("text"),
        createdAt = data.time("createdAt")
    )

    fun notification(id: String, data: Map<String, Any?>) = AppNotification(
        id = id,
        recipientUid = data.idOf("recipientUid"),
        senderId = data.idOf("senderId"),
        senderName = data.text("senderName"),
        type = data.text("type", NotificationType.SYSTEM.name),
        title = data.text("title"),
        body = data.text("body"),
        read = data.flag("read"),
        targetType = data.text("targetType", "notifications"),
        targetId = data.idOf("targetId"),
        peerId = data.idOf("peerId"),
        peerName = data.text("peerName"),
        serviceId = data.idOf("serviceId"),
        serviceTitle = data.text("serviceTitle"),
        userId = data.idOf("userId"),
        createdAt = data.time("createdAt")
    )

    private fun Map<String, Any?>.text(field: String, default: String = ""): String =
        (this[field] as? String)?.take(LONGEST_TEXT) ?: default

    /** Becomes part of a page's address. With a slash in it the app would look for a page that does not exist. */
    private fun Map<String, Any?>.idOf(field: String): String =
        (this[field] as? String)?.takeIf(plainId::matches).orEmpty()

    private fun Map<String, Any?>.idsOf(field: String): List<String> = photos(field).filter(plainId::matches)

    private fun Map<String, Any?>.texts(field: String): List<String> = photos(field).map { it.take(LONGEST_TEXT) }

    /** Photos are stored as very long texts, so they are not cut. */
    private fun Map<String, Any?>.photos(field: String): List<String> =
        (this[field] as? List<*>)?.filterIsInstance<String>().orEmpty()

    private fun Map<String, Any?>.textsByKey(field: String): Map<String, String> = buildMap {
        (this@textsByKey[field] as? Map<*, *>)?.forEach { (key, value) ->
            if (key is String && value is String) put(key, value.take(LONGEST_TEXT))
        }
    }

    private fun Map<String, Any?>.number(field: String, default: Int = 0): Int =
        (this[field] as? Number)?.toDouble()?.takeIf { it in wholeNumbers }?.toInt() ?: default

    private fun Map<String, Any?>.decimal(field: String, default: Double = 0.0): Double =
        (this[field] as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: default

    private fun Map<String, Any?>.flag(field: String, default: Boolean = false): Boolean =
        this[field] as? Boolean ?: default

    private fun Map<String, Any?>.time(field: String): Timestamp? = this[field] as? Timestamp
}

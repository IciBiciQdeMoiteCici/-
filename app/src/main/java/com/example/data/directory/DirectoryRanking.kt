package com.example.data.directory

import com.example.data.remote.ProfileReview
import kotlin.random.Random

/** The reviews a business owner received in УслугиБГ. Nothing here is imported or estimated. */
data class ReviewSummary(
    val count: Int = 0,
    val average: Double = 0.0,
    /** How many of them are from the last [DirectoryRanking.RECENT_DAYS] days. */
    val recentCount: Int = 0,
    val newestOnDay: Long? = null
)

/**
 * The marks a business can carry. They mean different things and are never interchangeable: being
 * approved is about the record, verified about its owner, trusted about the owner and the reviews. A
 * place among the first three is not a mark but a [DirectoryRank]. All of them are worked out from
 * the stored record and the reviews; there is no field in which anybody could switch one on.
 */
enum class DirectoryBadge(
    val label: String,
    /** What a screen reader says after the label. */
    val brief: String,
    val meaning: String
) {
    TRUSTED(
        "TRUSTED",
        "доказан собственик и много добри отзиви",
        "Собственикът е доказал, че управлява фирмата, и профилът има телефон или сайт. Потвърдена е от поне " +
            "${DirectoryRanking.TRUSTED_MIN_DAYS_VERIFIED} дни и има поне ${DirectoryRanking.TRUSTED_MIN_REVIEWS} отзива в " +
            "УслугиБГ, средна оценка от 4,5 нагоре и отзив от последната година."
    ),
    VERIFIED(
        "Потвърден",
        "собственикът е доказал, че управлява фирмата",
        "Собственикът е заявил профила и е доказал, че управлява фирмата."
    ),
    APPROVED(
        "APPROVED",
        "данните са одобрени за показване",
        "Данните са минали проверките на каталога, източникът им е посочен и имаме право да ги показваме. " +
            "Това не е оценка за работата на фирмата и не значи, че сме проверили собственика ѝ."
    )
}

/** A place among the first three of one group: one service, or one category, in one settlement. */
data class DirectoryRank(
    /** 1, 2 or 3. */
    val place: Int,
    /** The service or category the place is for. */
    val group: String
) {
    val label: String get() = when (place) {
        1 -> "Първо място"
        2 -> "Второ място"
        else -> "Трето място"
    }
}

/**
 * Ranking and badges, worked out on the device from the current records and reviews each time they
 * are shown, so a new review or a withdrawn profile counts at once. Only reviews written in
 * УслугиБГ count; the database accepts one only after both sides confirmed the finished job, and
 * only one per client.
 */
object DirectoryRanking {

    const val TOP = 3
    const val RECENT_DAYS = 365L

    const val FEATURED_MIN_REVIEWS = 3
    const val FEATURED_MIN_AVERAGE = 4.0

    const val TRUSTED_MIN_REVIEWS = 10
    const val TRUSTED_MIN_AVERAGE = 4.5
    const val TRUSTED_MIN_DAYS_VERIFIED = 30L

    /** A few perfect reviews must not beat many very good ones: every average starts from five reviews of 3.5. */
    const val PRIOR_REVIEWS = 5
    const val PRIOR_AVERAGE = 3.5
    private const val RECENCY_WEIGHT = 0.15
    private const val COMPLETENESS_WEIGHT = 0.10

    fun summarize(reviews: List<ProfileReview>, userId: String, today: Long): ReviewSummary {
        if (userId.isBlank()) return ReviewSummary()
        val own = reviews
            .filter { it.targetUserId == userId && it.authorId.isNotBlank() && it.authorId != userId && it.rating in 1..5 }
            .distinctBy { it.authorId }
        if (own.isEmpty()) return ReviewSummary()
        val days = own.mapNotNull { review -> (review.updatedAt ?: review.createdAt)?.let { DirectoryDays.today(it.toDate().time) } }
        return ReviewSummary(
            count = own.size,
            average = own.map { it.rating }.average(),
            recentCount = days.count { today - it <= RECENT_DAYS },
            newestOnDay = days.maxOrNull()
        )
    }

    /** Contact, own description, website and phone: what a person needs to decide and get in touch. */
    fun completeness(entry: DirectoryEntry): Double = listOf(
        entry.phone != null,
        entry.website.isNotBlank(),
        entry.descriptionOrigin == DescriptionOrigin.SUPPLIED_BY_BUSINESS && entry.description.isNotBlank(),
        entry.professions.isNotEmpty() && entry.city.isNotBlank()
    ).count { it } / 4.0

    /**
     * APPROVED: the record may be shown to the public. The licence allows it, the source is known,
     * accepted and can be named, the facts were checked against it, and no publication check fails.
     */
    fun isApproved(entry: DirectoryEntry, today: Long): Boolean =
        entry.isVisible && entry.verification != VerificationLevel.UNVERIFIED &&
            entry.reuse != ReusePermission.NOT_CONFIRMED && SourceRegistry.canImport(entry.sourceId) &&
            DirectoryQuality.review(entry, today).none { it.severity == IssueSeverity.ERROR }

    private fun hasContact(entry: DirectoryEntry): Boolean = entry.phone != null || entry.website.isNotBlank()

    fun canBeFeatured(entry: DirectoryEntry, reviews: ReviewSummary, today: Long): Boolean =
        entry.isVisible && entry.isOwnerVerified &&
            hasContact(entry) &&
            entry.descriptionOrigin == DescriptionOrigin.SUPPLIED_BY_BUSINESS && entry.description.isNotBlank() &&
            reviews.count >= FEATURED_MIN_REVIEWS && reviews.average >= FEATURED_MIN_AVERAGE &&
            isRecent(reviews, today)

    fun isTrusted(entry: DirectoryEntry, reviews: ReviewSummary, today: Long): Boolean =
        isApproved(entry, today) && entry.isOwnerVerified && hasContact(entry) &&
            today - (entry.ownerVerifiedOnDay ?: today) >= TRUSTED_MIN_DAYS_VERIFIED &&
            reviews.count >= TRUSTED_MIN_REVIEWS && reviews.average >= TRUSTED_MIN_AVERAGE &&
            isRecent(reviews, today)

    private fun isRecent(reviews: ReviewSummary, today: Long): Boolean =
        reviews.newestOnDay?.let { today - it <= RECENT_DAYS } ?: false

    fun score(entry: DirectoryEntry, reviews: ReviewSummary): Double {
        val rating = (PRIOR_REVIEWS * PRIOR_AVERAGE + reviews.count * reviews.average) / (PRIOR_REVIEWS + reviews.count)
        val recency = if (reviews.count == 0) 0.0 else reviews.recentCount.toDouble() / reviews.count
        return rating + RECENCY_WEIGHT * recency + COMPLETENESS_WEIGHT * completeness(entry)
    }

    /**
     * The best three of [group] (one service in one settlement), or fewer when fewer qualify. Equal
     * scores are settled by more reviews and then by name, so the order never changes by chance.
     */
    fun topThree(group: List<DirectoryEntry>, reviewsOf: (String) -> ReviewSummary, today: Long): List<DirectoryEntry> =
        group.distinctBy { it.id }
            .map { it to reviewsOf(it.ownerUserId) }
            .filter { (entry, reviews) -> canBeFeatured(entry, reviews, today) }
            .sortedWith(
                compareByDescending<Pair<DirectoryEntry, ReviewSummary>> { (entry, reviews) -> score(entry, reviews) }
                    .thenByDescending { (_, reviews) -> reviews.count }
                    .thenBy { (entry, _) -> DirectorySearch.sortName(entry.name) }
                    .thenBy { (entry, _) -> entry.id }
            )
            .take(TOP)
            .map { it.first }

    /** The places of [group], named after the service or category it was asked for. */
    fun ranks(
        group: List<DirectoryEntry>,
        name: String,
        reviewsOf: (String) -> ReviewSummary,
        today: Long
    ): Map<String, DirectoryRank> =
        topThree(group, reviewsOf, today).mapIndexed { index, entry -> entry.id to DirectoryRank(index + 1, name) }.toMap()

    /**
     * For businesses of one settlement: each one that is in the top three of some service, with its
     * best place. [verified] must hold all verified businesses there, or the order could be wrong.
     */
    fun ranksByService(
        verified: List<DirectoryEntry>,
        reviewsOf: (String) -> ReviewSummary,
        today: Long
    ): Map<String, DirectoryRank> = buildMap {
        verified.flatMap { it.professions }.distinct().mapNotNull(DirectoryProfessions::byId).forEach { service ->
            ranks(verified.filter { service.id in it.professions }, service.label, reviewsOf, today).forEach { (id, rank) ->
                if (rank.place < (this[id]?.place ?: Int.MAX_VALUE)) put(id, rank)
            }
        }
    }

    fun effectiveRating(entry: DirectoryEntry, reviews: ReviewSummary): Double = when {
        entry.rating > 0.0 -> entry.rating
        reviews.count > 0 -> reviews.average
        else -> 0.0
    }

    /**
     * Only the top [TOP] highest-rated eligible businesses in each (category, city) group
     * receive the [DirectoryBadge.APPROVED] badge. Entries with zero reviews and zero Firebase
     * rating never receive it automatically.
     */
    fun topApprovedIds(
        entries: List<DirectoryEntry>,
        reviewsOf: (String) -> ReviewSummary,
        today: Long
    ): Set<String> = entries
        .distinctBy { it.id }
        .filter { entry ->
            isApproved(entry, today) && (entry.rating > 0.0 || reviewsOf(entry.ownerUserId).count > 0)
        }
        .groupBy { it.category to DirectorySearch.sortName(it.city) }
        .values
        .flatMap { group ->
            group.map { it to reviewsOf(it.ownerUserId) }
                .sortedWith(
                    compareByDescending<Pair<DirectoryEntry, ReviewSummary>> { (entry, _) -> entry.rating }
                        .thenByDescending { (entry, reviews) -> if (reviews.count > 0) score(entry, reviews) else 0.0 }
                        .thenByDescending { (_, reviews) -> reviews.count }
                        .thenByDescending { (entry, _) -> completeness(entry) }
                        .thenBy { (entry, _) -> DirectorySearch.sortName(entry.name) }
                        .thenBy { (entry, _) -> entry.id }
                )
                .take(TOP)
                .map { (entry, _) -> entry.id }
        }
        .toSet()

    /**
     * The order of the recommended businesses: highest Firebase rating first, then a place among
     * the first three, then TRUSTED, then a verified owner, then how much the record says. Among
     * equals the order changes every day, so the same few names are not always in front.
     */
    fun recommended(
        entries: List<DirectoryEntry>,
        ranks: Map<String, DirectoryRank>,
        reviewsOf: (String) -> ReviewSummary,
        today: Long
    ): List<DirectoryEntry> = entries.filter { isApproved(it, today) }.sortedWith(
        compareByDescending<DirectoryEntry> { it.rating }
            .thenBy { ranks[it.id]?.place ?: (TOP + 1) }
            .thenByDescending { isTrusted(it, reviewsOf(it.ownerUserId), today) }
            .thenByDescending { it.isOwnerVerified }
            .thenByDescending { completeness(it) }
            .thenBy { turnOf(it.id, today) }
            .thenBy { it.id }
    )

    /** A number that mixes up equal businesses and is another one every day, the same on every phone. */
    fun turnOf(id: String, today: Long): Int = Random(id.hashCode() * 1_000_003L + today).nextInt()

    /** Every mark the business has earned, the most telling first. */
    fun badgesOf(
        entry: DirectoryEntry,
        reviews: ReviewSummary,
        today: Long,
        isTopApproved: Boolean = false
    ): List<DirectoryBadge> = buildList {
        if (!entry.isVisible) return@buildList
        if (isTrusted(entry, reviews, today)) add(DirectoryBadge.TRUSTED)
        if (entry.isOwnerVerified) add(DirectoryBadge.VERIFIED)
        if (isTopApproved && isApproved(entry, today)) add(DirectoryBadge.APPROVED)
    }
}

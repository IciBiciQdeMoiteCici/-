package com.example.data.directory

import com.example.data.remote.ProfileReview
import com.example.data.remote.ServiceCategory
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/** The top three and the badges. Businesses, people and reviews are invented. */
class DirectoryRankingTest {

    private val today = 20_800L

    private fun entry(id: String, owner: String = "owner-$id", verifiedDaysAgo: Long? = 60, name: String = "Фирма $id") = DirectoryEntry(
        id = id,
        name = name,
        category = ServiceCategory.AUTO_MOVING.name,
        professions = listOf("mechanic"),
        city = "Пловдив",
        phone = AuthorizedPhone("+35952612734", ContactBasis.SUPPLIED_BY_BUSINESS, PhoneKind.GEOGRAPHIC),
        website = "https://www.example.com",
        description = "Ремонт и поддръжка на автомобили.",
        descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS,
        sourceId = SourceRegistry.OVERTURE_PLACES,
        licenceRef = "CDLA-Permissive-2.0",
        reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION,
        importedOnDay = today - 100,
        publication = PublicationStatus.APPROVED_TO_PUBLISH,
        claim = if (verifiedDaysAgo == null) ClaimStatus.UNCLAIMED else ClaimStatus.CLAIMED,
        ownerUserId = if (verifiedDaysAgo == null) "" else owner,
        verification = if (verifiedDaysAgo == null) VerificationLevel.SOURCE_CHECKED else VerificationLevel.OWNER_VERIFIED,
        ownerVerifiedOnDay = verifiedDaysAgo?.let { today - it }
    )

    private fun reviews(owner: String, vararg ratings: Int, daysAgo: Long = 10) = ratings.mapIndexed { i, rating ->
        val time = Timestamp(Date((today - daysAgo) * 86_400_000L))
        ProfileReview(id = "$owner-$i", targetUserId = owner, authorId = "client-$i", rating = rating, comment = "ок", createdAt = time, updatedAt = time)
    }

    private fun top(entries: List<DirectoryEntry>, all: List<ProfileReview>) =
        DirectoryRanking.topThree(entries, { DirectoryRanking.summarize(all, it, today) }, today).map { it.id }

    @Test
    fun `the top three are the best reviewed verified businesses`() {
        val entries = listOf("a", "b", "c", "d").map { entry(it) }
        val all = reviews("owner-a", 4, 4, 4) + reviews("owner-b", 5, 5, 5, 5, 5) + reviews("owner-c", 5, 5, 4) + reviews("owner-d", 5, 5, 5)
        assertEquals(listOf("b", "d", "c"), top(entries, all))
    }

    @Test
    fun `fewer than three qualify, so fewer are shown`() {
        val entries = listOf("a", "b", "c").map { entry(it) }
        assertEquals(listOf("b"), top(entries, reviews("owner-b", 5, 5, 4) + reviews("owner-a", 5, 5)))
        assertTrue(top(entries, emptyList()).isEmpty())
    }

    @Test
    fun `an unclaimed, hidden, poorly rated, outdated or empty profile is never featured`() {
        val good = reviews("owner-a", 5, 5, 5)
        assertTrue(top(listOf(entry("a", verifiedDaysAgo = null)), good).isEmpty())
        assertTrue(top(listOf(entry("a").copy(publication = PublicationStatus.RESTRICTED)), good).isEmpty())
        assertTrue(top(listOf(entry("a")), reviews("owner-a", 4, 4, 3)).isEmpty())
        assertTrue(top(listOf(entry("a")), reviews("owner-a", 5, 5, 5, daysAgo = 400)).isEmpty())
        assertTrue(top(listOf(entry("a").copy(phone = null, website = "")), good).isEmpty())
        assertTrue(top(listOf(entry("a").copy(descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS)), good).isEmpty())
        assertEquals(listOf("a"), top(listOf(entry("a")), good))
    }

    @Test
    fun `many very good reviews beat a few perfect ones`() {
        val many = reviews("owner-a", *IntArray(40) { if (it % 5 == 0) 4 else 5 })
        assertEquals(listOf("a", "b"), top(listOf(entry("b"), entry("a")), many + reviews("owner-b", 5, 5, 5)))
    }

    @Test
    fun `equal businesses keep a fixed order and a new review counts at once`() {
        val entries = listOf(entry("x", name = "Бета"), entry("y", name = "Алфа"))
        val equal = reviews("owner-x", 5, 5, 5) + reviews("owner-y", 5, 5, 5)
        assertEquals(listOf("y", "x"), top(entries, equal))
        assertEquals(listOf("y", "x"), top(entries.reversed(), equal))
        val more = equal + ProfileReview(id = "new", targetUserId = "owner-x", authorId = "client-9", rating = 5, createdAt = Timestamp(Date(today * 86_400_000L)))
        assertEquals(listOf("x", "y"), top(entries, more))
    }

    @Test
    fun `own, repeated and impossible reviews do not count`() {
        val odd = reviews("owner-a", 5, 5) +
            ProfileReview(id = "self", targetUserId = "owner-a", authorId = "owner-a", rating = 5) +
            ProfileReview(id = "again", targetUserId = "owner-a", authorId = "client-0", rating = 5) +
            ProfileReview(id = "bad", targetUserId = "owner-a", authorId = "client-8", rating = 9)
        assertEquals(2, DirectoryRanking.summarize(odd, "owner-a", today).count)
        assertEquals(ReviewSummary(), DirectoryRanking.summarize(odd, "", today))
        assertEquals(0, DirectoryRanking.summarize(emptyList(), "owner-a", today).count)
    }

    @Test
    fun `on the home screen each service of a town has its own top three`() {
        val mechanics = listOf("a", "b", "c", "d").map { entry(it) }
        val tires = entry("t").copy(professions = listOf("tires", "mechanic"))
        val all = (mechanics + tires).flatMapIndexed { i, it -> reviews(it.ownerUserId, *IntArray(10 - i) { 5 }) }
        val ranks = DirectoryRanking.ranksByService(mechanics + tires, { DirectoryRanking.summarize(all, it, today) }, today)
        assertEquals(mapOf("a" to 1, "b" to 2, "c" to 3, "t" to 1), ranks.mapValues { it.value.place })
        assertEquals("the place says what it is for", DirectoryProfessions.byId("tires")!!.label, ranks.getValue("t").group)
        assertEquals(listOf("Първо място", "Второ място", "Трето място"), listOf("a", "b", "c").map { ranks.getValue(it).label })
    }

    @Test
    fun `recommended are the ranked, then the verified, then the records that say most`() {
        val entries = listOf(
            entry("bare", verifiedDaysAgo = null).copy(phone = null),
            entry("full", verifiedDaysAgo = null),
            entry("owner"),
            entry("first"),
            entry("hidden").copy(publication = PublicationStatus.RESTRICTED),
            entry("unclear", verifiedDaysAgo = null).copy(reuse = ReusePermission.NOT_CONFIRMED)
        )
        val ranks = mapOf("first" to DirectoryRank(1, "Автосервизи"))
        fun on(day: Long) = DirectoryRanking.recommended(entries, ranks, { ReviewSummary() }, day).map { it.id }
        assertEquals(listOf("first", "owner", "full", "bare"), on(today))
        assertEquals("the same all day", on(today), DirectoryRanking.recommended(entries.reversed(), ranks, { ReviewSummary() }, today).map { it.id })

        val equal = (1..12).map { entry("$it", verifiedDaysAgo = null) }
        val orders = (0..6L).map { day -> DirectoryRanking.recommended(equal, emptyMap(), { ReviewSummary() }, today + day).map { it.id } }
        assertTrue("equal records take turns", orders.distinct().size > 1)
    }

    private fun badges(entry: DirectoryEntry, all: List<ProfileReview>, isTopApproved: Boolean = false) =
        DirectoryRanking.badgesOf(entry, DirectoryRanking.summarize(all, entry.ownerUserId, today), today, isTopApproved)

    @Test
    fun `approved needs every one of its conditions`() {
        val record = entry("a", verifiedDaysAgo = null)
        assertTrue(DirectoryRanking.isApproved(record, today))
        mapOf(
            "not published" to record.copy(publication = PublicationStatus.PENDING_REVIEW),
            "hidden by a moderator" to record.copy(publication = PublicationStatus.RESTRICTED),
            "data never checked" to record.copy(verification = VerificationLevel.UNVERIFIED),
            "unclear right to publish" to record.copy(reuse = ReusePermission.NOT_CONFIRMED),
            "unknown source" to record.copy(sourceId = "somewhere"),
            "no licence" to record.copy(licenceRef = ""),
            "phone without a basis" to record.copy(phone = record.phone!!.copy(basis = ContactBasis.NONE)),
            "name that is not a name" to record.copy(name = "тест"),
            "picture without a licence" to record.copy(images = listOf(AuthorizedImage(url = "https://example.com/a.jpg", licence = "", credit = "")))
        ).forEach { (why, broken) -> assertFalse(why, DirectoryRanking.isApproved(broken, today)) }
    }

    @Test
    fun `no number of reviews makes an unclaimed business trusted, verified or ranked`() {
        val many = reviews("owner-a", *IntArray(50) { 5 })
        val unclaimed = entry("a", verifiedDaysAgo = null)
        assertEquals(emptyList<DirectoryBadge>(), badges(unclaimed, many))
        assertEquals(listOf(DirectoryBadge.APPROVED), badges(unclaimed, many, isTopApproved = true))
        // Even with the owner's id on it, a record stays unclaimed until a moderator has accepted the claim.
        val pending = unclaimed.copy(ownerUserId = "owner-a")
        assertEquals(emptyList<DirectoryBadge>(), badges(pending, many))
        assertTrue(top(listOf(unclaimed, pending), many).isEmpty())
    }

    @Test
    fun `approved, verified and trusted are earned separately`() {
        assertEquals(emptyList<DirectoryBadge>(), badges(entry("a", verifiedDaysAgo = null), emptyList()))
        assertEquals(listOf(DirectoryBadge.APPROVED), badges(entry("a", verifiedDaysAgo = null), emptyList(), isTopApproved = true))
        assertEquals(listOf(DirectoryBadge.VERIFIED), badges(entry("a"), reviews("owner-a", 5, 5, 5)))
        assertEquals(listOf(DirectoryBadge.VERIFIED, DirectoryBadge.APPROVED), badges(entry("a"), reviews("owner-a", 5, 5, 5), isTopApproved = true))
        val trusted = badges(entry("a"), reviews("owner-a", *IntArray(10) { 5 }), isTopApproved = true)
        assertEquals(listOf(DirectoryBadge.TRUSTED, DirectoryBadge.VERIFIED, DirectoryBadge.APPROVED), trusted)
        assertTrue(badges(entry("a").copy(publication = PublicationStatus.RESTRICTED), emptyList(), isTopApproved = true).isEmpty())
    }

    @Test
    fun `only the top three businesses per category and city earn APPROVED`() {
        val sameGroup = listOf(
            entry("a", verifiedDaysAgo = null).copy(rating = 9.8),
            entry("b", verifiedDaysAgo = null).copy(rating = 7.2),
            entry("c", verifiedDaysAgo = null).copy(rating = 5.1),
            entry("d", verifiedDaysAgo = null).copy(rating = 3.0),
            entry("unrated", verifiedDaysAgo = null)
        )
        val otherCity = entry("sofia", verifiedDaysAgo = null).copy(city = "София", rating = 2.0)
        val topIds = DirectoryRanking.topApprovedIds(sameGroup + otherCity, { ReviewSummary() }, today)
        assertEquals(setOf("a", "b", "c", "sofia"), topIds)
        assertFalse("fourth business in same group does not get APPROVED", "d" in topIds)
        assertFalse("zero-rating and zero-review business does not get APPROVED", "unrated" in topIds)
    }

    @Test
    fun `recommended places highest firebase rating at the very top`() {
        val rated = entry("rated", verifiedDaysAgo = null).copy(rating = 10.0)
        val verified = entry("verified")
        val ranks = mapOf("verified" to DirectoryRank(1, "Автосервизи"))
        val ordered = DirectoryRanking.recommended(listOf(verified, rated), ranks, { ReviewSummary() }, today).map { it.id }
        assertEquals(listOf("rated", "verified"), ordered)
    }

    @Test
    fun `trusted needs ten good recent reviews and a month since verification`() {
        val ten = reviews("owner-a", 5, 5, 5, 5, 5, 4, 4, 4, 4, 5)
        assertTrue(DirectoryBadge.TRUSTED in badges(entry("a"), ten))
        assertFalse(DirectoryBadge.TRUSTED in badges(entry("a", verifiedDaysAgo = 29), ten))
        assertFalse(DirectoryBadge.TRUSTED in badges(entry("a"), ten.drop(1)))
        assertFalse(DirectoryBadge.TRUSTED in badges(entry("a"), reviews("owner-a", 5, 5, 5, 5, 4, 4, 4, 4, 4, 4)))
        assertFalse(DirectoryBadge.TRUSTED in badges(entry("a"), reviews("owner-a", *IntArray(10) { 5 }, daysAgo = 500)))
        assertFalse(DirectoryBadge.TRUSTED in badges(entry("a", verifiedDaysAgo = null), ten))
        assertFalse("no contact", DirectoryBadge.TRUSTED in badges(entry("a").copy(phone = null, website = ""), ten))
        assertFalse("data not approved", DirectoryBadge.TRUSTED in badges(entry("a").copy(reuse = ReusePermission.NOT_CONFIRMED), ten))
    }

    @Test
    fun `the explanation of each badge says what it does not mean`() {
        assertTrue(DirectoryBadge.APPROVED.meaning.contains("не е оценка"))
        assertTrue(listOf(
            DirectoryRanking.TRUSTED_MIN_REVIEWS, DirectoryRanking.TRUSTED_MIN_DAYS_VERIFIED, DirectoryRanking.TRUSTED_MIN_AVERAGE.toString().replace('.', ',')
        ).all { DirectoryBadge.TRUSTED.meaning.contains("$it ") })
        assertEquals(3, DirectoryBadge.entries.map { it.label }.toSet().size)
    }
}

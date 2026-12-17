package com.example.data.remote

import com.example.data.location.BulgarianLocations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * The app's data must keep fitting the Firestore rules. The model checks run everywhere; the rule
 * checks read the project's firestore.rules (read-only) and are skipped when the file is not next to
 * the app module.
 */
class FirestoreCompatibilityTest {

    /** Written only by a moderator's decision, see docs/USER_SAFETY_PLAN.md. */
    private val moderationFields = setOf("hiddenByModerator", "hiddenReason")

    /** Hidden admin ranking field set in Firebase Console only; never written by the client. */
    private val adminRankingFields = setOf("rating")

    private fun fieldsOf(type: Class<*>) =
        type.declaredFields.map { it.name }.filterNot { it.startsWith("$") || it == "Companion" }.toSet()

    private val rules: String? by lazy {
        listOf(File("../firestore.rules"), File("firestore.rules")).firstOrNull { it.isFile }?.readText()
    }

    private fun requireRules(): String {
        assumeTrue("firestore.rules not found next to the app module", rules != null)
        return rules!!
    }

    @Test
    fun `user profile fields are unchanged`() {
        assertEquals(
            setOf(
                "id", "userId", "displayName", "headline", "city", "bio", "skills", "hourlyRateBgn", "phone", "role",
                "interestedCategories", "customServices", "portfolioDescription", "portfolioImages",
                "onboardingCompleted", "photoUrl", "createdAt", "updatedAt"
            ),
            fieldsOf(UserProfile::class.java)
        )
    }

    @Test
    fun `listing fields are unchanged`() {
        assertEquals(
            setOf(
                "id", "ownerId", "ownerName", "ownerTitle", "ownerCity", "ownerCities", "ownerPhone",
                "companyName", "companyAddress", "companyWebsite", "workingHours", "title",
                "listingType", "category", "subcategory", "subcategories", "customCategory", "pricingType",
                "description", "tags", "galleryImages", "basicTitle", "basicDesc", "basicPriceBgn", "basicDays",
                "standardTitle", "standardDesc", "standardPriceBgn", "standardDays", "premiumTitle", "premiumDesc",
                "premiumPriceBgn", "premiumDays", "active", "listingStatus", "createdAt", "updatedAt"
            ) + moderationFields + adminRankingFields,
            fieldsOf(ServiceListing::class.java)
        )
    }

    @Test
    fun `the owner of a listing can save all of its fields except a moderator's decision`() {
        val listings = requireRules().substringAfter("match /services/{serviceId} {").substringBefore("match /reviews/{reviewId} {")
        val accepted = Regex("""hasOnly\(\[(.*?)]\)""", RegexOption.DOT_MATCHES_ALL).findAll(listings)
            .map { list -> Regex("'(\\w+)'").findAll(list.groupValues[1]).map { it.groupValues[1] }.toSet() }.toList()
        val ownFields = fieldsOf(ServiceListing::class.java) - moderationFields - adminRankingFields - "id"
        assertEquals(
            "a new listing, a changed one, and one that is taken down because its owner is leaving",
            listOf(ownFields, ownFields - "ownerId" - "createdAt", setOf("active")), accepted
        )
    }

    @Test
    fun `order fields are unchanged`() {
        assertEquals(
            setOf(
                "id", "serviceId", "serviceTitle", "sellerId", "sellerName", "buyerId", "buyerName", "participantUids",
                "packageTier", "priceBgn", "deliveryDays", "requirements", "status", "reviewed", "createdAt", "updatedAt"
            ),
            fieldsOf(Order::class.java)
        )
    }

    @Test
    fun `the categories are exactly the ones the rules accept`() {
        val block = Regex("""category in \[(.*?)]""", RegexOption.DOT_MATCHES_ALL).find(requireRules())
        assertTrue("category list not found in the rules", block != null)
        val allowed = Regex("'([A-Z_]+)'").findAll(block!!.groupValues[1]).map { it.groupValues[1] }.toSet()
        assertEquals(allowed, ServiceCategory.entries.map { it.name }.toSet())
    }

    @Test
    fun `the place limit per listing matches the rules`() {
        val limit = Regex("""ownerCities\.size\(\) <= (\d+)""").find(requireRules())?.groupValues?.get(1)?.toInt()
        assertEquals(limit, ServiceCatalog.MAX_LISTING_PLACES)
        assertTrue(
            "the limit can be reached by choosing districts, so the wizard must check it",
            BulgarianLocations.subAreasOf("София").size > ServiceCatalog.MAX_LISTING_PLACES
        )
    }

    @Test
    fun `every place label fits the profile city field`() {
        val maxCity = Regex("""data\.city\.size\(\) <= (\d+)""").find(requireRules())?.groupValues?.get(1)?.toInt()
        assertTrue("city limit not found in the rules", maxCity != null)
        val labels = BULGARIAN_CITIES + listOf(ServiceCatalog.NATIONWIDE, ServiceCatalog.REMOTE)
        val tooLong = labels.filter { it.length > maxCity!! }
        assertTrue("$tooLong", tooLong.isEmpty())
    }
}

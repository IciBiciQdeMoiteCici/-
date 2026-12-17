package com.example.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Field
import java.lang.reflect.Modifier

/** Whatever somebody has saved, the app gets an entry that it can show. All entries are invented. */
class MarketplaceDocumentTest {

    private class Kind(val name: String, val empty: Any, val read: (String, Map<String, Any?>) -> Any) {
        /** Every field of the model, also one that is added later. The ID is not stored in the document. */
        val fields: List<Field> = empty::class.java.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic && it.name != "id" }
            .onEach { it.isAccessible = true }

        /** A value of the right kind for each field, different from the default and from the other fields. */
        val complete: Map<String, Any> = fields.withIndex().associate { (index, field) ->
            field.name to when (field.type) {
                String::class.java -> "value_of_${field.name}"
                Int::class.java -> 100L + index
                Double::class.java -> 100.5 + index
                Boolean::class.java -> !(field.get(empty) as Boolean)
                Timestamp::class.java -> Timestamp(1_000L + index, 0)
                List::class.java -> listOf("first", "of_${field.name}")
                Map::class.java -> mapOf("anna" to "of_${field.name}")
                else -> error("${field.name} is a ${field.type}: teach MarketplaceDocument and this test to read it")
            }
        }
    }

    private val kinds = listOf(
        Kind("profile", UserProfile("x"), MarketplaceDocument::profile),
        Kind("listing", ServiceListing("x"), MarketplaceDocument::listing),
        Kind("review", Review("x"), MarketplaceDocument::review),
        Kind("profile review", ProfileReview("x"), MarketplaceDocument::profileReview),
        Kind("order", Order("x"), MarketplaceDocument::order),
        Kind("chat", ChatThread("x"), MarketplaceDocument::thread),
        Kind("message", ChatMessage("x"), MarketplaceDocument::message),
        Kind("notification", AppNotification("x"), MarketplaceDocument::notification)
    )

    // One value of every kind that the database knows.
    private val values: List<Any?> = listOf(
        "5", 5L, 1.5, true, false, null, Timestamp(5, 0), GeoPoint(1.0, 2.0), listOf("5"), mapOf("x" to "5"), listOf(5L, null), mapOf("x" to 5L)
    )

    private fun fits(field: Field, value: Any?): Boolean = when (field.type) {
        String::class.java -> value is String
        Int::class.java, Double::class.java -> value is Number
        Boolean::class.java -> value is Boolean
        Timestamp::class.java -> value is Timestamp
        List::class.java -> value is List<*>
        else -> value is Map<*, *>
    }

    @Test
    fun `every field of a complete entry is read`() {
        for (kind in kinds) {
            val entry = kind.read("x", kind.complete)
            for (field in kind.fields) {
                val expected = kind.complete.getValue(field.name).let { if (it is Long) it.toInt() else it }
                assertEquals("${kind.name}: ${field.name}", expected, field.get(entry))
            }
        }
    }

    @Test
    fun `an entry with nothing in it gets the values of a new one`() {
        for (kind in kinds) assertEquals(kind.empty, kind.read("x", emptyMap()))
    }

    @Test
    fun `a value of another kind counts as not given, and everything else stays`() {
        var checked = 0
        for (kind in kinds) for (field in kind.fields) for (value in values) {
            if (fits(field, value)) continue
            val entry = kind.read("x", kind.complete + (field.name to value))
            assertEquals("${kind.name}: ${field.name} = $value", kind.read("x", kind.complete - field.name), entry)
            checked++
        }
        assertTrue("$checked values", checked > 500)
    }

    @Test
    fun `only what is not a text is left out of a list and of the names`() {
        val mixed = listOf("а", 5L, null, "", mapOf("x" to 1L), true, "б")
        val listing = MarketplaceDocument.listing("x", mapOf("ownerCities" to mixed, "subcategories" to mixed, "tags" to mixed, "galleryImages" to mixed))
        for (list in listOf(listing.ownerCities, listing.subcategories, listing.tags, listing.galleryImages)) assertEquals(listOf("а", "", "б"), list)
        val thread = MarketplaceDocument.thread("x", mapOf("participantNames" to mapOf("anna" to "Анна", "boris" to 5L, "vera" to null)))
        assertEquals(mapOf("anna" to "Анна"), thread.participantNames)
    }

    @Test
    fun `numbers are whole and fit, or they count as not given`() {
        fun days(value: Any?) = MarketplaceDocument.order("x", mapOf("deliveryDays" to value)).deliveryDays
        assertEquals(30, days(30L))
        assertEquals(30, days(30.9))
        assertEquals(-5, days(-5L))
        assertEquals(Int.MAX_VALUE, days(Int.MAX_VALUE.toLong()))
        for (value in listOf(Int.MAX_VALUE + 1L, Long.MIN_VALUE, 1e300, Double.NaN, Double.POSITIVE_INFINITY)) assertEquals(1, days(value))
    }

    @Test
    fun `an ID that would lead to no page counts as not given`() {
        val ids = mapOf(
            "order" to listOf("serviceId", "sellerId", "buyerId"),
            "notification" to listOf("targetId", "peerId", "serviceId", "userId", "senderId", "recipientUid"),
            "listing" to listOf("ownerId"), "profile" to listOf("userId"), "review" to listOf("authorId"),
            "profile review" to listOf("targetUserId", "authorId"), "message" to listOf("senderId"), "chat" to listOf("lastSenderId", "completionRequestedBy")
        )
        for ((name, fields) in ids) {
            val kind = kinds.single { it.name == name }
            for (field in fields.map { id -> kind.fields.single { it.name == id } }) {
                fun read(id: String) = field.get(kind.read("x", mapOf(field.name to id)))
                for (id in listOf("AbCdEfGhIjKlMnOpQrStUvWxYz01", "anna_boris", "a-1", "deleted")) assertEquals(id, read(id))
                for (id in odd) assertEquals("", read(id))
            }
        }
        for (field in listOf("participantUids", "readByUids", "completionConfirmedBy", "completionRatedByUids")) {
            val thread = MarketplaceDocument.thread("x", mapOf(field to odd + "anna" + 5L + "boris"))
            assertEquals(ChatThread("x"), thread.copy(participantUids = emptyList(), readByUids = emptyList(), completionConfirmedBy = emptyList(), completionRatedByUids = emptyList()))
            assertEquals(field, listOf("anna", "boris"), thread.participantUids + thread.readByUids + thread.completionConfirmedBy + thread.completionRatedByUids)
        }
        assertEquals(listOf("anna"), MarketplaceDocument.order("x", mapOf("participantUids" to odd + "anna")).participantUids)
        assertEquals(listOf("anna"), MarketplaceDocument.message("x", mapOf("participantUids" to odd + "anna")).participantUids)
    }

    private val odd = listOf("l1/reviews/r1", "a?b", "a#b", "a%2Fb", "a b", "a\n", "", " ", "x".repeat(129))

    @Test
    fun `an endless text is cut, a photo is not`() {
        val endless = "я".repeat(50_000)
        val listing = MarketplaceDocument.listing("x", mapOf("basicTitle" to endless, "subcategories" to listOf(endless), "galleryImages" to listOf(endless)))
        assertEquals(MarketplaceDocument.LONGEST_TEXT, listing.basicTitle.length)
        assertEquals(MarketplaceDocument.LONGEST_TEXT, listing.subcategories.single().length)
        assertEquals(endless, listing.galleryImages.single())
        val thread = MarketplaceDocument.thread("x", mapOf("participantNames" to mapOf("anna" to endless)))
        assertEquals(MarketplaceDocument.LONGEST_TEXT, thread.participantNames.getValue("anna").length)
    }

    @Test
    fun `listing rating reads finite numbers and defaults missing or non-finite values to zero`() {
        assertEquals(0.0, MarketplaceDocument.listing("x", emptyMap()).rating, 0.0001)
        assertEquals(4.75, MarketplaceDocument.listing("x", mapOf("rating" to 4.75)).rating, 0.0001)
        assertEquals(5.0, MarketplaceDocument.listing("x", mapOf("rating" to 5L)).rating, 0.0001)
        assertEquals(0.0, MarketplaceDocument.listing("x", mapOf("rating" to Double.NaN)).rating, 0.0001)
        assertEquals(0.0, MarketplaceDocument.listing("x", mapOf("rating" to "5.0")).rating, 0.0001)
    }
}

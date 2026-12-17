package com.example.data.directory

import com.example.data.remote.ServiceCategory
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/** What is stored for a business and what the app accepts back. All businesses are invented. */
class DirectoryDocumentTest {

    private val today = DirectoryDays.fromText("2026-12-15")!!

    private fun entry() = DirectoryEntry(
        id = "overture-places-1",
        name = "Електро Пример ЕООД",
        category = ServiceCategory.PLUMBING_ELECTRIC.name,
        professions = listOf("electrician"),
        city = "Варна",
        district = "Варна — Приморски",
        province = "Варна",
        phone = AuthorizedPhone("+35952612734", ContactBasis.LICENSED_PROVIDER, PhoneKind.GEOGRAPHIC),
        website = "https://www.example.com/",
        sourceId = SourceRegistry.OVERTURE_PLACES,
        sourceRecordUrl = "https://docs.overturemaps.org/guides/places/",
        sourceRecordId = "1",
        licenceRef = "CDLA-Permissive-2.0",
        reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION,
        quality = DataQuality.SERVICE_STATED_IN_NAME,
        importedOnDay = today - 1,
        lastVerifiedOnDay = today,
        verification = VerificationLevel.SOURCE_CHECKED,
        publication = PublicationStatus.APPROVED_TO_PUBLISH,
        lastAuditId = "import-1"
    ).withFreshNeutralDescription()

    private fun stored(entry: DirectoryEntry = entry()) = DirectoryDocument.provider(entry) + ("updatedAt" to Timestamp(Date(today * 86_400_000L + 5_000)))

    @Test
    fun `an entry survives being stored and read`() {
        assertEquals(entry().copy(updatedOnDay = today), DirectoryDocument.entry("overture-places-1", stored()))
    }

    @Test
    fun `the record names its source, licence, date, status and quality`() {
        val data = stored()
        assertEquals("Overture Maps — Places", data["sourceName"])
        assertEquals("https://docs.overturemaps.org/guides/places/", data["sourceUrl"])
        assertEquals("CDLA-Permissive-2.0", data["licenceRef"])
        assertEquals("ALLOWED_BY_LICENCE_WITH_ATTRIBUTION", data["reuse"])
        assertEquals("2026-12-14", data["collectedOn"])
        assertEquals("APPROVED_TO_PUBLISH", data["status"])
        assertEquals("SOURCE_CHECKED", data["verification"])
        assertEquals("SERVICE_STATED_IN_NAME", data["quality"])
        // The app writes the neutral description itself; only a business's own text is stored.
        assertEquals("", data["description"])
    }

    @Test
    fun `nothing is stored or shown as a rating for an imported business`() {
        assertTrue(stored().keys.none { it.contains("rating", true) || it.contains("review", true) || it.contains("featured", true) || it.contains("trusted", true) })
    }

    @Test
    fun `a damaged or unknown record is skipped, not shown half-right`() {
        listOf("status" to "PUBLISHED", "status" to null, "name" to "", "city" to "", "category" to "PLUMBERS", "sourceId" to "olx", "collectedOn" to "вчера").forEach { (field, value) ->
            assertNull(field, DirectoryDocument.entry("x", stored() + (field to value)))
        }
        val odd = DirectoryDocument.entry("x", stored() + mapOf("phone" to "123", "website" to "javascript:alert(1)", "professions" to listOf("electrician", "wizard", 5)))!!
        assertNull(odd.phone)
        assertEquals("", odd.website)
        assertEquals(listOf("electrician"), odd.professions)
    }

    @Test
    fun `a claim without a verification date never counts as verified`() {
        val claimed = stored() + mapOf("claimStatus" to "CLAIMED", "ownerUid" to "user-1")
        assertFalse(DirectoryDocument.entry("x", claimed)!!.isOwnerVerified)
        assertFalse(DirectoryDocument.entry("x", claimed + ("ownerVerifiedOn" to "2026-12-15"))!!.isOwnerVerified)
        assertTrue(DirectoryDocument.entry("x", claimed + mapOf("ownerVerifiedOn" to "2026-12-15", "verification" to "OWNER_VERIFIED"))!!.isOwnerVerified)
    }

    @Test
    fun `an update carries only what changed and never the source facts`() {
        val before = entry().copy(claim = ClaimStatus.CLAIMED, ownerUserId = "user-1", verification = VerificationLevel.OWNER_VERIFIED, ownerVerifiedOnDay = today)
        val after = (OwnerEdits.save(before, "user-1", "", "https://www.example.com/", "Изграждаме електрически инсталации във Варна и района.", ServiceArea.LOCAL, today) as WorkflowResult.Done).value
        assertEquals(setOf("phone", "phoneBasis", "description", "descriptionOrigin"), DirectoryDocument.changes(before, after).keys)

        val erased = (RemovalWorkflow.erase(before, today) as WorkflowResult.Done).value
        val changes = DirectoryDocument.changes(before, erased)
        assertTrue(changes.keys.none { it in DirectoryDocument.fixedFields })
        assertEquals("", changes["name"])
        assertEquals(emptyList<String>(), changes["searchKeys"])
        assertEquals("REJECTED", changes["status"])
        val readBack = DirectoryDocument.entry("x", DirectoryDocument.provider(erased))!!
        assertEquals(before.suppressionKeys(), readBack.suppressedAs)
    }

    @Test
    fun `an owner who leaves the app has the same effect as a moderator taking the management back`() {
        val managed = entry().copy(
            claim = ClaimStatus.CLAIMED, ownerUserId = "user-1", verification = VerificationLevel.OWNER_VERIFIED, ownerVerifiedOnDay = today,
            description = "Изграждаме електрически инсталации във Варна и района.", descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS,
            serviceArea = ServiceArea.NATIONWIDE
        )
        listOf(
            managed,
            managed.copy(phone = AuthorizedPhone("+359888123456", ContactBasis.SUPPLIED_BY_BUSINESS, PhoneKind.MOBILE)),
            managed.copy(phone = null, website = "", publication = PublicationStatus.RESTRICTED)
        ).forEach { before ->
            val revoked = (ClaimWorkflow.revoke(before) as WorkflowResult.Done).value
            assertEquals(DirectoryDocument.changes(before, revoked), DirectoryDocument.givenUp(stored(before)))
        }
        assertTrue(DirectoryDocument.givenUp(stored(managed)).keys.none { it in DirectoryDocument.fixedFields })
    }

    @Test
    fun `claims and requests survive being stored and read`() {
        val claim = ClaimRequest("e1", "Електро Пример", "user-1", VerificationMethod.WEBSITE_TOKEN, "UBG-ABCD2345", "Управител", "бележка", today)
        assertEquals(claim, DirectoryDocument.claimRequest(DirectoryDocument.claim(claim) + ("createdAt" to Timestamp(Date(today * 86_400_000L)))))
        val request = DirectoryRequest("e1", "Електро Пример", "user-1", RequestType.CORRECTION, CorrectableField.CITY, "Бургас", submittedOnDay = today)
        assertEquals(request, DirectoryDocument.directoryRequest(DirectoryDocument.request(request) + ("createdAt" to Timestamp(Date(today * 86_400_000L)))))
        assertNull(DirectoryDocument.claimRequest(mapOf("providerId" to "e1")))
    }

    @Test
    fun `the audit record names the fields, not their values`() {
        val audit = DirectoryDocument.audit(AuditEntry(AuditAction.OWNER_EDITED, "e1", "user-1", AuditRole.OWNER), setOf("website", "phone"))
        assertEquals(listOf("phone", "website"), audit["changedFields"])
        assertEquals("OWNER_EDITED", audit["action"])
        assertFalse(audit.values.any { it.toString().contains("example.com") })
    }

    @Test
    fun `rating is read from Firestore without being written back by the client`() {
        assertEquals(0.0, DirectoryDocument.entry("overture-places-1", stored())!!.rating, 0.0001)
        assertEquals(9.5, DirectoryDocument.entry("overture-places-1", stored() + ("rating" to 9.5))!!.rating, 0.0001)
        assertEquals(4.0, DirectoryDocument.entry("overture-places-1", stored() + ("rating" to 4L))!!.rating, 0.0001)
        assertFalse(DirectoryDocument.provider(entry().copy(rating = 9.5)).containsKey("rating"))
    }
}

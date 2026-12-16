package com.example.data.directory

import com.example.data.remote.ServiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Claiming, owner edits, requests, removal, publication review and the source registry. */
class DirectoryWorkflowsTest {

    private val today = LocalDate.of(2026, 12, 14).toEpochDay()

    private fun entry(
        phone: AuthorizedPhone? = null,
        website: String = "",
        claim: ClaimStatus = ClaimStatus.UNCLAIMED,
        owner: String = "",
        publication: PublicationStatus = PublicationStatus.APPROVED_TO_PUBLISH,
        licence: String = "consent:form-v1",
        reuse: ReusePermission = ReusePermission.SUPPLIED_BY_OWNER
    ) = DirectoryEntry(
        id = "e1",
        name = "Електро Пример",
        category = ServiceCategory.PLUMBING_ELECTRIC.name,
        professions = listOf("electrician"),
        city = "Варна",
        province = "Варна",
        phone = phone,
        website = website,
        sourceId = SourceRegistry.OWNER_SUBMITTED,
        sourceRecordId = "form-1",
        licenceRef = licence,
        reuse = reuse,
        registrationId = "200000001",
        importedOnDay = today - 10,
        publication = publication,
        verification = if (claim == ClaimStatus.CLAIMED) VerificationLevel.OWNER_VERIFIED else VerificationLevel.SOURCE_CHECKED,
        ownerVerifiedOnDay = if (claim == ClaimStatus.CLAIMED) today - 5 else null,
        claim = claim,
        ownerUserId = owner
    )

    private val landline = AuthorizedPhone("+35952612734", ContactBasis.SUPPLIED_BY_BUSINESS, PhoneKind.GEOGRAPHIC)
    private val mobile = AuthorizedPhone("+359888512734", ContactBasis.SUPPLIED_BY_BUSINESS, PhoneKind.MOBILE)

    private fun <T> done(result: WorkflowResult<T>): T {
        assertTrue("expected success, got $result", result is WorkflowResult.Done)
        return (result as WorkflowResult.Done).value
    }

    private fun refused(result: WorkflowResult<*>) = assertTrue("expected refusal, got $result", result is WorkflowResult.Refused)

    private fun claim(method: VerificationMethod = VerificationMethod.REGISTRY_CONTACT, user: String = "user-1") =
        ClaimRequest("e1", "Електро Пример", user, method, code = "UBG-ABCD2345", role = "Управител", submittedOnDay = today)

    @Test
    fun `codes are never sent to a mobile number from a source`() {
        assertEquals(listOf(VerificationMethod.REGISTRY_CONTACT), ClaimWorkflow.methodsFor(entry(phone = mobile)))
        assertTrue(VerificationMethod.CODE_BY_LISTED_LANDLINE in ClaimWorkflow.methodsFor(entry(phone = landline)))
        assertTrue(VerificationMethod.WEBSITE_TOKEN in ClaimWorkflow.methodsFor(entry(website = "https://www.example.com")))
    }

    @Test
    fun `codes are random and easy to read out`() {
        val codes = (1..200).map { ClaimWorkflow.newCode() }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.all { Regex("UBG-[A-HJ-NP-Z2-9]{8}").matches(it) })
    }

    @Test
    fun `a claim changes nothing until a moderator approves it`() {
        val sent = done(ClaimWorkflow.submit(entry(), claim()))
        assertEquals(RequestStatus.PENDING, sent.status)
        assertEquals("e1_user-1", sent.id)
        // A second person can still ask, so a false claim cannot block the real owner.
        done(ClaimWorkflow.submit(entry(), claim(user = "user-2")))

        val (owned, request) = done(ClaimWorkflow.approve(entry(), sent, "moderator", today))
        assertEquals(ClaimStatus.CLAIMED, owned.claim)
        assertEquals("user-1", owned.ownerUserId)
        assertTrue(owned.isOwnerVerified)
        assertEquals(today, owned.ownerVerifiedOnDay)
        assertEquals(RequestStatus.APPROVED, request.status)
        assertEquals(ListingOrigin.DIRECTORY_CLAIMED, owned.origin)
        assertEquals("Фирмен профил, управляван от собственика", owned.provenance().title)
    }

    @Test
    fun `a claim is refused when the business, the person or the method does not fit`() {
        refused(ClaimWorkflow.submit(entry(), claim(VerificationMethod.CODE_BY_LISTED_LANDLINE)))
        refused(ClaimWorkflow.submit(entry(), claim().copy(role = " ")))
        refused(ClaimWorkflow.submit(entry(), claim().copy(entryId = "other")))
        refused(ClaimWorkflow.submit(entry(), claim(user = "")))
        refused(ClaimWorkflow.submit(entry(claim = ClaimStatus.CLAIMED, owner = "user-9"), claim()))
        refused(ClaimWorkflow.submit(entry(publication = PublicationStatus.RESTRICTED), claim()))
        refused(ClaimWorkflow.submit(entry(publication = PublicationStatus.REJECTED), claim()))
    }

    @Test
    fun `nobody approves their own claim and an owned business has no second owner`() {
        refused(ClaimWorkflow.approve(entry(), claim(user = "moderator"), "moderator", today))
        refused(ClaimWorkflow.approve(entry(claim = ClaimStatus.CLAIMED, owner = "user-9"), claim(), "moderator", today))
        refused(ClaimWorkflow.approve(entry(), claim().copy(status = RequestStatus.REJECTED), "moderator", today))
    }

    @Test
    fun `a claim can be refused only with a reason`() {
        refused(ClaimWorkflow.reject(claim(), today, " "))
        val request = done(ClaimWorkflow.reject(claim(), today, "Кодът не беше потвърден"))
        assertEquals(RequestStatus.REJECTED, request.status)
        assertEquals("Кодът не беше потвърден", request.decisionNote)
    }

    @Test
    fun `taking a business back removes what the owner supplied and hides it for a new check`() {
        val owned = entry(phone = mobile, website = "https://www.example.com", claim = ClaimStatus.CLAIMED, owner = "user-1")
            .copy(description = "Наш текст", descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS)
        val back = done(ClaimWorkflow.revoke(owned))
        assertEquals(ClaimStatus.UNCLAIMED, back.claim)
        assertEquals("", back.ownerUserId)
        assertNull(back.phone)
        assertEquals("", back.description)
        assertEquals("", back.website)
        assertFalse(back.isVisible)
        assertFalse(back.isOwnerVerified)
        refused(ClaimWorkflow.revoke(entry()))
    }

    @Test
    fun `only the verified owner edits a claimed entry and may add a mobile number`() {
        val owned = entry(claim = ClaimStatus.CLAIMED, owner = "user-1")
        refused(OwnerEdits.setPhone(owned, "someone-else", "0888 512 734", today))
        refused(OwnerEdits.setPhone(entry(), "user-1", "0888 512 734", today))
        refused(OwnerEdits.setPhone(owned, "user-1", "0888 000 000", today))
        refused(OwnerEdits.setPhone(owned.copy(publication = PublicationStatus.RESTRICTED), "user-1", "0888 512 734", today))
        val updated = done(OwnerEdits.setPhone(owned, "user-1", "0888 512 734", today))
        assertEquals(PhoneKind.MOBILE, updated.phone?.kind)
        assertEquals(ContactBasis.SUPPLIED_BY_BUSINESS, updated.phone?.basis)
    }

    @Test
    fun `an owner's form is saved whole or not at all`() {
        val owned = entry(claim = ClaimStatus.CLAIMED, owner = "user-1")
        val text = "Изграждаме и ремонтираме електрически инсталации във Варна."
        val saved = done(OwnerEdits.save(owned, "user-1", "0888 512 734", "www.example.com", text, ServiceArea.NATIONWIDE, today))
        assertEquals("https://www.example.com", saved.website)
        assertEquals(DescriptionOrigin.SUPPLIED_BY_BUSINESS, saved.descriptionOrigin)
        assertEquals(ServiceArea.NATIONWIDE, saved.serviceArea)
        refused(OwnerEdits.save(owned, "user-1", "0888 512 734", "not a site", text, ServiceArea.LOCAL, today))
        refused(OwnerEdits.save(owned, "user-1", "", "", "Кратко", ServiceArea.LOCAL, today))
        // The form cannot touch what decides where the business is found.
        assertEquals(listOf(owned.name, owned.category, owned.professions, owned.city), listOf(saved.name, saved.category, saved.professions, saved.city))
    }

    private fun correction(field: CorrectableField, value: String, by: String = "user-7") =
        DirectoryRequest("e1", "Електро Пример", by, RequestType.CORRECTION, field = field, proposedValue = value, submittedOnDay = today)

    @Test
    fun `a description written from the facts follows corrections, the business's own text does not change`() {
        val neutral = entry().withFreshNeutralDescription()
        assertTrue(neutral.description.contains("във Варна"))
        val moved = done(CorrectionWorkflow.apply(neutral, correction(CorrectableField.CITY, "Бургас"), today)).first
        assertTrue(moved.description, moved.description.contains("в Бургас"))
        assertFalse(moved.description.contains("Варна"))
        assertEquals("Бургас", moved.province)

        val renamed = done(CorrectionWorkflow.apply(neutral, correction(CorrectableField.NAME, "Електро Пример 2"), today)).first
        assertTrue(renamed.description.startsWith("Електро Пример 2 предлага"))

        val ownText = neutral.copy(description = "Наш текст", descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS)
        assertEquals("Наш текст", done(CorrectionWorkflow.apply(ownText, correction(CorrectableField.CITY, "Бургас"), today)).first.description)

        val owned = ownText.copy(claim = ClaimStatus.CLAIMED, ownerUserId = "user-1")
        val cleared = done(OwnerEdits.setDescription(owned, "user-1", "", today))
        assertEquals(DescriptionOrigin.NEUTRAL_FACTS, cleared.descriptionOrigin)
        assertTrue(cleared.description.startsWith("Електро Пример предлага"))
    }

    @Test
    fun `a service correction uses the directory's own list and sets the category`() {
        val moved = done(CorrectionWorkflow.apply(entry(), correction(CorrectableField.SERVICE, "air_conditioning, heating"), today)).first
        assertEquals(listOf("air_conditioning", "heating"), moved.professions)
        assertEquals(ServiceCategory.REPAIRS_APPLIANCES.name, moved.category)
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.SERVICE, "wizard"), today))
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.SERVICE, ""), today))
    }

    @Test
    fun `a correction may remove contact data but not add it, whoever asks`() {
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.PHONE, "052 612 734"), today))
        assertNull(done(CorrectionWorkflow.apply(entry(phone = landline), correction(CorrectableField.PHONE, ""), today)).first.phone)
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.DESCRIPTION, "Чужд текст"), today))
        val owned = entry(claim = ClaimStatus.CLAIMED, owner = "user-1")
        refused(CorrectionWorkflow.apply(owned, correction(CorrectableField.PHONE, "052 612 734", by = "user-1"), today))
        assertEquals("+35952612734", done(OwnerEdits.setPhone(owned, "user-1", "052 612 734", today)).phone?.e164)
    }

    @Test
    fun `place corrections stay inside the city`() {
        val moved = done(CorrectionWorkflow.apply(entry(), correction(CorrectableField.CITY, "Варна — Приморски"), today)).first
        assertEquals("Варна", moved.city)
        assertEquals("Варна — Приморски", moved.district)
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.DISTRICT, "Лозенец"), today))
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.WEBSITE, "not a site"), today))
        refused(CorrectionWorkflow.apply(entry(), correction(CorrectableField.NAME, "тест"), today))
        refused(RequestWorkflow.reject(correction(CorrectableField.NAME, "Ново име"), today, ""))
    }

    private fun request(type: RequestType, reason: RequestReason, details: String = "") =
        DirectoryRequest("e1", "Електро Пример", "user-9", type, reason = reason, details = details, submittedOnDay = today)

    @Test
    fun `a request needs the facts a moderator needs to check it`() {
        done(RequestWorkflow.submit(entry(), request(RequestType.OBJECTION, RequestReason.PERSONAL_DATA)))
        done(RequestWorkflow.submit(entry(), correction(CorrectableField.PHONE, "").copy(details = "Номерът е сменен")))
        refused(RequestWorkflow.submit(entry(), correction(CorrectableField.PHONE, "")))
        refused(RequestWorkflow.submit(entry(), request(RequestType.REMOVAL, RequestReason.FRAUD)))
        refused(RequestWorkflow.submit(entry(), request(RequestType.REPORT, RequestReason.FRAUD, "кратко")))
        refused(RequestWorkflow.submit(entry(), request(RequestType.REPORT, RequestReason.FRAUD, "д".repeat(1001))))
        assertEquals("e1_user-9_REMOVAL", request(RequestType.REMOVAL, RequestReason.OWNER_REQUEST).id)
    }

    @Test
    fun `only a moderator hides an entry, and erasing it leaves nothing but its id`() {
        // Sending a removal request returns the request itself: the entry stays as it is, so a rival cannot hide it.
        val sent = done(RequestWorkflow.submit(entry(phone = landline), request(RequestType.OBJECTION, RequestReason.PERSONAL_DATA)))
        assertEquals(RequestStatus.PENDING, sent.status)

        val hidden = done(RemovalWorkflow.restrict(entry(phone = landline)))
        assertEquals(PublicationStatus.RESTRICTED, hidden.publication)
        assertFalse(hidden.isVisible)

        val erased = done(RemovalWorkflow.erase(hidden, today))
        assertEquals(PublicationStatus.REJECTED, erased.publication)
        assertEquals("", erased.name)
        assertEquals("", erased.registrationId)
        assertEquals("", erased.city + erased.district + erased.province + erased.category + erased.website + erased.description)
        assertTrue(erased.professions.isEmpty())
        assertNull(erased.phone)
        assertEquals("e1", erased.id)
        listOf("src:${SourceRegistry.OWNER_SUBMITTED}:form-1", "tel:+35952612734", "reg:200000001").forEach {
            assertTrue(it, suppressionHash(it) in erased.suppressedAs)
        }
        assertFalse("the hashes hide the number", erased.suppressedAs.any { it.contains("612734") })
        refused(RemovalWorkflow.erase(erased, today))
        refused(PublicationReview.approve(erased, today))

        val again = DirectoryImporter().run(
            listOf(
                DirectoryImportRecord(
                    sourceId = SourceRegistry.OWNER_SUBMITTED, sourceRecordId = "form-1", licenceRef = "consent:form-v1",
                    name = "Електро Пример", category = ServiceCategory.PLUMBING_ELECTRIC.name, city = "Варна"
                )
            ),
            emptyList(), erased.suppressedAs, today
        )
        assertEquals(IssueCode.SUPPRESSED, again.rejected.single().issues.single().code)
    }

    @Test
    fun `an entry hidden during a check returns only through a moderator`() {
        val hidden = done(RemovalWorkflow.restrict(entry()))
        val shown = done(PublicationReview.approve(hidden, today))
        assertTrue(shown.isVisible)
        assertEquals(today, shown.lastVerifiedOnDay)
    }

    @Test
    fun `publication needs a moderator, a right to use the data and a clean record`() {
        val approved = done(PublicationReview.approve(entry(publication = PublicationStatus.PENDING_REVIEW), today))
        assertEquals(PublicationStatus.APPROVED_TO_PUBLISH, approved.publication)
        assertEquals(VerificationLevel.SOURCE_CHECKED, approved.verification)
        refused(PublicationReview.approve(entry(), today))
        refused(PublicationReview.approve(entry(publication = PublicationStatus.PENDING_REVIEW, licence = ""), today))
        refused(PublicationReview.approve(entry(publication = PublicationStatus.PENDING_REVIEW, reuse = ReusePermission.NOT_CONFIRMED), today))
    }

    @Test
    fun `entries not checked for a year are flagged`() {
        val old = entry().copy(importedOnDay = today - 400)
        assertTrue(DirectoryQuality.review(old, today).any { it.code == IssueCode.OUTDATED })
        assertTrue(DirectoryQuality.review(entry(), today).none { it.code == IssueCode.OUTDATED })
    }

    @Test
    fun `only the sources the owner approved may be imported`() {
        val importable = SourceRegistry.sources.filter { SourceRegistry.canImport(it.id) }.map { it.id }
        assertEquals(listOf(SourceRegistry.OWNER_SUBMITTED, SourceRegistry.OVERTURE_PLACES), importable)
        listOf(SourceRegistry.OLX_BG, SourceRegistry.ALO_BG, SourceRegistry.GOOGLE_PLACES, SourceRegistry.GOLDEN_PAGES_BG).forEach {
            assertEquals(LicenceVerdict.NOT_SUITABLE, SourceRegistry.byId(it)!!.verdict)
        }
        assertEquals(LicenceVerdict.UNCLEAR_NEEDS_PERMISSION, SourceRegistry.byId(SourceRegistry.BAZAR_BG)!!.verdict)
    }

    @Test
    fun `every source names its licence, review date and credit line`() {
        val ids = SourceRegistry.sources.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        SourceRegistry.sources.forEach {
            assertTrue(it.id, it.name.isNotBlank() && it.licence.isNotBlank() && it.attribution.isNotBlank())
            assertEquals(it.id, if (it.id == SourceRegistry.OVERTURE_PLACES) "2026-12-15" else "2026-12-14", it.reviewedOn)
        }
    }

    @Test
    fun `marketplace listings say they are user listings and unverified`() {
        val provenance = marketplaceProvenance()
        assertEquals(ListingOrigin.MARKETPLACE_USER, provenance.origin)
        assertEquals(VerificationLevel.UNVERIFIED, provenance.verification)
        assertEquals("Обява от потребител на УслугиБГ", provenance.title)
    }
}

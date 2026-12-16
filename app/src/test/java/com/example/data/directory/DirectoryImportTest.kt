package com.example.data.directory

import com.example.data.remote.ServiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Import pipeline, quality checks and duplicate detection. Every business, number and address
 * here is invented for the test; websites use the reserved example.com domain.
 */
class DirectoryImportTest {

    private val today = LocalDate.of(2026, 12, 14).toEpochDay()

    private fun record(
        sourceId: String = SourceRegistry.OWNER_SUBMITTED,
        id: String = "form-1",
        name: String = "Електро Пример ЕООД",
        category: String = ServiceCategory.PLUMBING_ELECTRIC.name,
        subcategories: List<String> = listOf("Монтаж на ключове и контакти"),
        city: String = "Варна",
        district: String = "",
        phone: String = "",
        basis: ContactBasis = ContactBasis.NONE,
        website: String = "",
        description: String = "",
        reusable: Boolean = false,
        images: List<AuthorizedImage> = emptyList(),
        registrationId: String = "",
        licence: String = "consent:form-v1"
    ) = DirectoryImportRecord(
        sourceId = sourceId,
        sourceRecordId = id,
        licenceRef = licence,
        name = name,
        category = category,
        subcategories = subcategories,
        city = city,
        district = district,
        phone = phone,
        phoneBasis = basis,
        website = website,
        description = description,
        descriptionReusable = reusable,
        images = images,
        registrationId = registrationId
    )

    private val importer = DirectoryImporter()
    /** For checks of field rules, as if a source had been approved. No real source is approved here. */
    private val anySource = DirectoryImporter(canImport = { true })

    private fun codes(issues: List<QualityIssue>) = issues.map { it.code }.toSet()

    @Test
    fun `sources that are not approved are refused before any check`() {
        val sources = listOf(
            SourceRegistry.OLX_BG, SourceRegistry.ALO_BG, SourceRegistry.BAZAR_BG, SourceRegistry.GOLDEN_PAGES_BG,
            SourceRegistry.GOOGLE_PLACES, SourceRegistry.WIKIDATA, SourceRegistry.OPENSTREETMAP,
            SourceRegistry.FSQ_OS_PLACES, SourceRegistry.COMMERCIAL_REGISTER
        )
        val result = importer.run(sources.mapIndexed { i, s -> record(sourceId = s, id = "r$i") }, emptyList(), emptySet(), today)
        assertTrue(result.imported.isEmpty())
        assertEquals(sources.size, result.rejected.size)
        result.rejected.forEach { assertEquals(listOf(IssueCode.SOURCE_NOT_APPROVED), it.issues.map { i -> i.code }) }

        val unknown = importer.run(listOf(record(sourceId = "some-website")), emptyList(), emptySet(), today)
        assertEquals(IssueCode.SOURCE_UNKNOWN, unknown.rejected.single().issues.single().code)
    }

    @Test
    fun `a business's own submission enters review, unverified and unpublished`() {
        val result = importer.run(
            listOf(
                record(
                    district = "Приморски",
                    subcategories = listOf("Монтаж на ключове и контакти", "Несъществуваща услуга"),
                    phone = "0888 512 734",
                    basis = ContactBasis.SUPPLIED_BY_BUSINESS,
                    website = "www.example.com",
                    description = "Текст от фирмата.",
                    reusable = true
                )
            ),
            emptyList(), emptySet(), today
        )
        val imported = result.imported.single()
        val entry = imported.entry
        assertEquals("Варна", entry.city)
        assertEquals("Варна — Приморски", entry.district)
        assertEquals(listOf("Монтаж на ключове и контакти"), entry.subcategories)
        assertTrue(IssueCode.UNKNOWN_SUBCATEGORY in codes(imported.issues))
        assertEquals("+359888512734", entry.phone?.e164)
        assertEquals(ContactBasis.SUPPLIED_BY_BUSINESS, entry.phone?.basis)
        assertEquals("https://www.example.com", entry.website)
        assertEquals(DescriptionOrigin.SUPPLIED_BY_BUSINESS, entry.descriptionOrigin)
        assertEquals(PublicationStatus.PENDING_REVIEW, entry.publication)
        assertEquals(ReusePermission.SUPPLIED_BY_OWNER, entry.reuse)
        assertEquals(VerificationLevel.UNVERIFIED, entry.verification)
        assertNull(entry.lastVerifiedOnDay)
        assertEquals(ListingOrigin.DIRECTORY_IMPORTED, entry.origin)
        assertEquals(today, entry.importedOnDay)
        val provenance = entry.provenance()
        assertEquals("Фирма от каталога", provenance.title)
        assertEquals("Данните са подадени от фирмата", provenance.attribution)
    }

    @Test
    fun `the one approved outside source gives entries that still wait for a moderator`() {
        val company = record(sourceId = SourceRegistry.OVERTURE_PLACES, id = "11111111-2222-3333-4444-555555555555", licence = "CDLA-Permissive-2.0")
            .copy(subcategories = emptyList(), professions = listOf("electrician"), quality = DataQuality.SERVICE_STATED_IN_NAME)
        val entry = importer.run(listOf(company), emptyList(), emptySet(), today).imported.single().entry
        assertEquals("overture-places-11111111-2222-3333-4444-555555555555", entry.id)
        assertEquals(PublicationStatus.PENDING_REVIEW, entry.publication)
        assertEquals(ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION, entry.reuse)
        assertEquals(listOf("electrician"), entry.professions)
        assertEquals("Варна", entry.province)
        assertTrue(entry.description, entry.description.endsWith("Посочени услуги: Електротехници."))

        // The same record again gets the same id, so a second import cannot create a second entry.
        val again = importer.run(listOf(company), listOf(entry), emptySet(), today)
        assertTrue(again.imported.isEmpty())
        assertEquals(IssueCode.DUPLICATE, again.rejected.single().issues.last().code)
    }

    @Test
    fun `a service outside the catalogue or the category is refused`() {
        listOf(listOf("wizard"), listOf("electrician", "mechanic")).forEach { professions ->
            val result = importer.run(listOf(record().copy(professions = professions)), emptyList(), emptySet(), today)
            assertTrue(IssueCode.UNKNOWN_PROFESSION in codes(result.rejected.single().issues))
        }
    }

    @Test
    fun `records without a licence reference or a place are refused`() {
        assertTrue(IssueCode.MISSING_LICENCE in codes(importer.run(listOf(record(licence = "")), emptyList(), emptySet(), today).rejected.single().issues))
        listOf("", "Цяла България", "Дистанционно", "asdf").forEach { city ->
            val rejected = importer.run(listOf(record(city = city)), emptyList(), emptySet(), today).rejected.single()
            assertTrue("$city", IssueCode.MISSING_LOCATION in codes(rejected.issues))
        }
    }

    @Test
    fun `places are matched to the catalogue without guessing`() {
        fun place(city: String, district: String = "") =
            importer.run(listOf(record(city = city, district = district)), emptyList(), emptySet(), today).imported.single()

        assertEquals("Варна", place("Varna").entry.city)
        place("София — Лозенец").entry.let {
            assertEquals("София", it.city)
            assertEquals("София — Лозенец", it.district)
        }
        place("Варна", "Лозенец").let {
            assertEquals("another city's district is not attached", "", it.entry.district)
            assertTrue(IssueCode.DISTRICT_MISMATCH in codes(it.issues))
        }
        place("Галата").let {
            assertEquals("Галата", it.entry.city)
            assertTrue(IssueCode.UNKNOWN_LOCATION in codes(it.issues))
        }
    }

    @Test
    fun `bad names and categories are refused`() {
        listOf("", "тест", "1234").forEach { name ->
            val rejected = importer.run(listOf(record(name = name)), emptyList(), emptySet(), today).rejected
            assertEquals(name, 1, rejected.size)
        }
        val badCategory = importer.run(listOf(record(category = "PLUMBERS")), emptyList(), emptySet(), today)
        assertTrue(IssueCode.INVALID_CATEGORY in codes(badCategory.rejected.single().issues))
        val odd = importer.run(listOf(record(name = "Електро www.example.com")), emptyList(), emptySet(), today)
        assertTrue(IssueCode.NAME_NEEDS_REVIEW in codes(odd.imported.single().issues))
    }

    @Test
    fun `a phone is kept only with a basis, and third-party mobiles wait for the business`() {
        fun phoneOf(raw: String, basis: ContactBasis) =
            anySource.run(listOf(record(sourceId = SourceRegistry.WIKIDATA, phone = raw, basis = basis)), emptyList(), emptySet(), today)
                .imported.single()

        phoneOf("0888 512 734", ContactBasis.LICENSED_PROVIDER).let {
            assertNull(it.entry.phone)
            assertTrue(IssueCode.MOBILE_NEEDS_CONSENT in codes(it.issues))
        }
        assertEquals("+35952612734", phoneOf("052 612 734", ContactBasis.LICENSED_PROVIDER).entry.phone?.e164)
        phoneOf("052 612 734", ContactBasis.NONE).let {
            assertNull(it.entry.phone)
            assertTrue(IssueCode.PHONE_WITHOUT_BASIS in codes(it.issues))
        }
        assertTrue(IssueCode.PREMIUM_PHONE in codes(phoneOf("090 312 345", ContactBasis.OFFICIAL_BUSINESS_SOURCE).issues))
        assertTrue(IssueCode.PLACEHOLDER_PHONE in codes(phoneOf("0888 000 000", ContactBasis.SUPPLIED_BY_BUSINESS).issues))
        assertTrue(IssueCode.INVALID_PHONE in codes(phoneOf("12345", ContactBasis.SUPPLIED_BY_BUSINESS).issues))
    }

    @Test
    fun `a description that may not be reused is replaced by a neutral one built from facts`() {
        val imported = anySource.run(
            listOf(record(sourceId = SourceRegistry.WIKIDATA, description = "Текст от чужд сайт", reusable = false)),
            emptyList(), emptySet(), today
        ).imported.single()
        assertEquals(DescriptionOrigin.NEUTRAL_FACTS, imported.entry.descriptionOrigin)
        assertTrue(imported.entry.description.startsWith("Електро Пример ЕООД предлага услуги"))
        assertTrue(imported.entry.description.contains("във Варна"))
        assertTrue(IssueCode.DESCRIPTION_NOT_REUSABLE in codes(imported.issues))
    }

    @Test
    fun `images need https, a licence and a credit`() {
        val images = listOf(
            AuthorizedImage("https://www.example.com/a.jpg", "CC BY 4.0", "Автор Пример"),
            AuthorizedImage("https://www.example.com/b.jpg", "", ""),
            AuthorizedImage("http://www.example.com/c.jpg", "CC0", "Автор")
        )
        val imported = importer.run(listOf(record(images = images)), emptyList(), emptySet(), today).imported.single()
        assertEquals(listOf("https://www.example.com/a.jpg"), imported.entry.images.map { it.url })
        assertTrue(IssueCode.IMAGE_WITHOUT_LICENCE in codes(imported.issues))
        assertTrue(IssueCode.INVALID_IMAGE in codes(imported.issues))
    }

    @Test
    fun `a business that asked to be removed is not imported again`() {
        val rec = record(phone = "052 612 734", basis = ContactBasis.SUPPLIED_BY_BUSINESS)
        val result = importer.run(listOf(rec), emptyList(), setOf(suppressionHash("tel:+35952612734")), today)
        assertTrue(IssueCode.SUPPRESSED in codes(result.rejected.single().issues))
    }

    private fun existing(
        id: String = "known-1",
        name: String = "Електро Груп",
        city: String = "Варна",
        registrationId: String = ""
    ) = DirectoryEntry(
        id = id, name = name, category = ServiceCategory.PLUMBING_ELECTRIC.name, city = city,
        sourceId = SourceRegistry.OWNER_SUBMITTED, licenceRef = "consent:form-v1",
        registrationId = registrationId, importedOnDay = today - 30, publication = PublicationStatus.APPROVED_TO_PUBLISH
    )

    @Test
    fun `the same registration number is a duplicate and goes to review instead of a second entry`() {
        val result = importer.run(
            listOf(record(name = "Електро Груп ООД", registrationId = "200000001")),
            listOf(existing(registrationId = "200000001")), emptySet(), today
        )
        assertTrue(result.imported.isEmpty())
        assertTrue(IssueCode.DUPLICATE in codes(result.rejected.single().issues))
        assertEquals(MatchStrength.SAME_IDENTIFIER, result.review.single().match.strength)
        assertEquals("known-1", result.review.single().match.otherId)
    }

    @Test
    fun `a similar name alone is only a possible duplicate and nothing is merged`() {
        val result = importer.run(listOf(record(name = "„Електро Груп“ ЕООД")), listOf(existing()), emptySet(), today)
        val imported = result.imported.single()
        assertTrue(IssueCode.POSSIBLE_DUPLICATE in codes(imported.issues))
        assertEquals(MatchStrength.POSSIBLE, result.review.single().match.strength)
    }

    @Test
    fun `different registration numbers or different cities are different businesses`() {
        val differentIds = importer.run(
            listOf(record(name = "Електро Груп", registrationId = "200000002")),
            listOf(existing(registrationId = "200000001")), emptySet(), today
        )
        assertTrue(differentIds.review.isEmpty())
        assertEquals(1, differentIds.imported.size)

        val otherCity = importer.run(listOf(record(name = "Електро Груп", city = "Бургас")), listOf(existing()), emptySet(), today)
        assertTrue(otherCity.review.isEmpty())
    }

    @Test
    fun `two records in one batch with the same phone are caught`() {
        val result = importer.run(
            listOf(
                record(id = "form-1", name = "Първа Пример", phone = "052 612 734", basis = ContactBasis.SUPPLIED_BY_BUSINESS),
                record(id = "form-2", name = "Втора Пример", phone = "+359 52 612 734", basis = ContactBasis.SUPPLIED_BY_BUSINESS)
            ),
            emptyList(), emptySet(), today
        )
        assertEquals(1, result.imported.size)
        assertTrue(IssueCode.DUPLICATE in codes(result.rejected.single().issues))
    }

    @Test
    fun `duplicate keys ignore legal forms, punctuation and shared platforms`() {
        assertEquals("електро груп", DuplicateDetector.normalizeName("„Електро Груп“ ЕООД"))
        assertEquals("example.com", DuplicateDetector.websiteKey("https://www.example.com/contacts"))
        assertEquals("facebook.com/elektrogroup", DuplicateDetector.websiteKey("facebook.com/elektrogroup"))
        assertNull(DuplicateDetector.websiteKey("https://facebook.com/"))
    }
}

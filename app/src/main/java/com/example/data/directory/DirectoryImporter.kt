package com.example.data.directory

import java.security.MessageDigest

/** One raw record handed over by a source adapter, exactly as the source gave it. */
data class DirectoryImportRecord(
    val sourceId: String,
    val sourceRecordId: String,
    val sourceRecordUrl: String = "",
    /** Licence or permission reference for this record, e.g. "CC0-1.0" or a consent reference. */
    val licenceRef: String = "",
    val name: String,
    val category: String,
    val subcategories: List<String> = emptyList(),
    /** [DirectoryProfession] ids from the category above. */
    val professions: List<String> = emptyList(),
    val quality: DataQuality = DataQuality.NOT_REVIEWED,
    val city: String,
    val district: String = "",
    val serviceArea: ServiceArea = ServiceArea.LOCAL,
    val phone: String = "",
    val phoneBasis: ContactBasis = ContactBasis.NONE,
    val website: String = "",
    val description: String = "",
    /** True only when the source's licence, or the business itself, allows reusing [description]. */
    val descriptionReusable: Boolean = false,
    val images: List<AuthorizedImage> = emptyList(),
    val registrationId: String = ""
)

/**
 * The document id of an imported business. It depends only on the source's own record id, so
 * importing the same record twice can never create a second entry.
 */
fun directoryEntryId(sourceId: String, sourceRecordId: String): String = "$sourceId-$sourceRecordId"

data class ImportedEntry(val entry: DirectoryEntry, val issues: List<QualityIssue>)

data class RejectedRecord(val record: DirectoryImportRecord, val issues: List<QualityIssue>)

/** A pair a person must look at: [recordKey] is "sourceId:sourceRecordId" of the incoming record. */
data class ReviewItem(val recordKey: String, val match: DuplicateMatch)

data class ImportResult(
    val imported: List<ImportedEntry>,
    val rejected: List<RejectedRecord>,
    val review: List<ReviewItem>
)

/**
 * Keys that keep a removed business from coming back on the next import. They are hashes, so the
 * erased record does not go on holding the business's phone number or website.
 */
fun DirectoryEntry.suppressionKeys(): Set<String> =
    suppressionKeys(sourceId, sourceRecordId, registrationId, phone?.e164, website)

fun DirectoryImportRecord.suppressionKeys(): Set<String> =
    suppressionKeys(sourceId, sourceRecordId, registrationId, (BulgarianPhone.check(phone) as? PhoneCheck.Valid)?.e164, website)

private fun suppressionKeys(sourceId: String, recordId: String, registrationId: String, phone: String?, website: String): Set<String> =
    buildSet {
        if (recordId.isNotBlank()) add("src:$sourceId:$recordId")
        if (registrationId.isNotBlank()) add("reg:${registrationId.trim()}")
        phone?.let { add("tel:$it") }
        DuplicateDetector.websiteKey(website)?.let { add("web:$it") }
    }.map(::suppressionHash).toSet()

/** The first 128 bits of SHA-256, in hexadecimal. */
internal fun suppressionHash(key: String): String =
    MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).take(16).joinToString("") { "%02x".format(it) }

/**
 * Turns source records into directory entries waiting for review. It refuses every source that
 * is not approved in [SourceRegistry], refuses records without a licence reference, honours
 * removal requests, drops fields that fail checks instead of repairing them, and never
 * publishes: every entry starts as [PublicationStatus.PENDING_REVIEW] and [VerificationLevel.UNVERIFIED].
 */
class DirectoryImporter(
    private val canImport: (String) -> Boolean = SourceRegistry::canImport,
    private val sourceOf: (String) -> DataSource? = SourceRegistry::byId
) {

    fun run(
        records: List<DirectoryImportRecord>,
        existing: List<DirectoryEntry>,
        suppressedKeys: Set<String>,
        today: Long
    ): ImportResult {
        val imported = mutableListOf<ImportedEntry>()
        val rejected = mutableListOf<RejectedRecord>()
        val review = mutableListOf<ReviewItem>()

        for (record in records) {
            val recordKey = "${record.sourceId}:${record.sourceRecordId}"
            val gate = gateIssues(record, suppressedKeys)
            if (gate.isNotEmpty()) {
                rejected += RejectedRecord(record, gate)
                continue
            }

            val issues = mutableListOf<QualityIssue>()
            val name = DirectoryQuality.checkName(record.name).also { issues += it.issues }
            val place = DirectoryQuality.checkPlace(record.city, record.district).also { issues += it.issues }
            val category = DirectoryQuality.checkCategory(record.category, record.subcategories).also { issues += it.issues }
            val phone = DirectoryQuality.checkPhone(record.phone, record.phoneBasis).also { issues += it.issues }
            val website = DirectoryQuality.checkWebsite(record.website).also { issues += it.issues }
            val images = DirectoryQuality.checkImages(record.images).also { issues += it.issues }

            val placeValue = place.value
            val categoryValue = category.value
            if (issues.any { it.code.blocksRecord } || placeValue == null || categoryValue == null) {
                rejected += RejectedRecord(record, issues)
                continue
            }

            val (serviceCategory, subcategories) = categoryValue
            val professions = record.professions.distinct().mapNotNull(DirectoryProfessions::byId)
            if (professions.size != record.professions.distinct().size || professions.any { it.category != serviceCategory }) {
                rejected += RejectedRecord(record, issues + QualityIssue(IssueCode.UNKNOWN_PROFESSION, "professions"))
                continue
            }
            val ownWords = record.sourceId == SourceRegistry.OWNER_SUBMITTED
            val description: String
            val descriptionOrigin: DescriptionOrigin
            if (record.description.isNotBlank() && record.descriptionReusable) {
                description = record.description.trim()
                descriptionOrigin = if (ownWords) DescriptionOrigin.SUPPLIED_BY_BUSINESS else DescriptionOrigin.LICENSED_FROM_SOURCE
            } else {
                if (record.description.isNotBlank()) {
                    issues += QualityIssue(IssueCode.DESCRIPTION_NOT_REUSABLE, "description")
                }
                description = DirectoryQuality.neutralDescription(
                    name.value, serviceCategory, professions.map { it.label }.ifEmpty { subcategories }, placeValue.city
                )
                descriptionOrigin = DescriptionOrigin.NEUTRAL_FACTS
            }

            val entry = DirectoryEntry(
                id = directoryEntryId(record.sourceId, record.sourceRecordId),
                name = name.value,
                category = serviceCategory.name,
                subcategories = subcategories,
                professions = professions.map { it.id },
                city = placeValue.city,
                district = placeValue.district,
                province = DirectoryQuality.provinceOf(placeValue.city),
                serviceArea = record.serviceArea,
                phone = phone.value,
                website = website.value,
                description = description,
                descriptionOrigin = descriptionOrigin,
                images = images.value,
                sourceId = record.sourceId,
                sourceRecordUrl = record.sourceRecordUrl.trim(),
                sourceRecordId = record.sourceRecordId,
                licenceRef = record.licenceRef.trim(),
                reuse = if (ownWords) ReusePermission.SUPPLIED_BY_OWNER else ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION,
                quality = record.quality,
                registrationId = record.registrationId.trim(),
                importedOnDay = today
            )

            val known = existing + imported.map { it.entry }
            val matches = DuplicateDetector.findMatches(entry, known)
            val strong = known.firstOrNull { it.id == entry.id }
                ?.let { DuplicateMatch(it.id, MatchStrength.SAME_IDENTIFIER, listOf("същият запис в източника")) }
                ?: matches.firstOrNull { it.strength == MatchStrength.SAME_IDENTIFIER }
            if (strong != null) {
                // Same business already known: a person compares the two and decides what to update.
                review += ReviewItem(recordKey, strong)
                rejected += RejectedRecord(record, issues + QualityIssue(IssueCode.DUPLICATE, "record", strong.otherId))
                continue
            }
            matches.forEach { match ->
                review += ReviewItem(recordKey, match)
                issues += QualityIssue(IssueCode.POSSIBLE_DUPLICATE, "record", match.otherId)
            }
            imported += ImportedEntry(entry, issues)
        }
        return ImportResult(imported, rejected, review)
    }

    private fun gateIssues(record: DirectoryImportRecord, suppressedKeys: Set<String>): List<QualityIssue> {
        val source = sourceOf(record.sourceId)
            ?: return listOf(QualityIssue(IssueCode.SOURCE_UNKNOWN, "source", record.sourceId))
        if (!canImport(source.id)) return listOf(QualityIssue(IssueCode.SOURCE_NOT_APPROVED, "source", source.name))
        val issues = mutableListOf<QualityIssue>()
        if (record.licenceRef.isBlank()) issues += QualityIssue(IssueCode.MISSING_LICENCE, "licence")
        if (source.attribution.isBlank()) issues += QualityIssue(IssueCode.MISSING_ATTRIBUTION, "source")
        if (record.suppressionKeys().any { it in suppressedKeys }) issues += QualityIssue(IssueCode.SUPPRESSED, "record")
        return issues
    }
}

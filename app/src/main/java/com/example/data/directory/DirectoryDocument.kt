package com.example.data.directory

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val DAY_MS = 86_400_000L

/** Days since 1970-01-01 (UTC), stored in the database as "2026-12-15". */
object DirectoryDays {

    fun today(nowMillis: Long = System.currentTimeMillis()): Long = Math.floorDiv(nowMillis, DAY_MS)

    fun toText(day: Long): String = format().format(Date(day * DAY_MS))

    fun fromText(text: String): Long? =
        if (!text.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) null
        else runCatching { format().parse(text)?.time?.let { Math.floorDiv(it, DAY_MS) } }.getOrNull()

    private fun format() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }
}

/**
 * Translates between the app's directory models and the stored documents. Reading is strict: a
 * document with a missing or unknown status, place, category or source is skipped instead of being
 * shown half-right. The time fields (createdAt, updatedAt) are set by the server.
 */
object DirectoryDocument {

    const val SCHEMA_VERSION = 1L

    /** Set when a record is imported and never changed afterwards. */
    val fixedFields = setOf(
        "schemaVersion", "sourceId", "sourceName", "sourceRecordId", "licenceRef", "reuse",
        "collectedOn", "importBatchId", "createdAt"
    )

    fun provider(entry: DirectoryEntry): Map<String, Any> {
        val source = SourceRegistry.byId(entry.sourceId)
        val ownText = entry.descriptionOrigin != DescriptionOrigin.NEUTRAL_FACTS
        return mapOf(
            "schemaVersion" to SCHEMA_VERSION,
            "name" to entry.name,
            "sortName" to if (entry.name.isBlank()) "" else DirectorySearch.sortName(entry.name),
            "searchKeys" to DirectorySearch.keysOf(entry),
            "category" to entry.category,
            "professions" to entry.professions,
            "city" to entry.city,
            "district" to entry.district,
            "province" to entry.province,
            "serviceArea" to entry.serviceArea.name,
            "phone" to entry.phone?.e164.orEmpty(),
            "phoneBasis" to (entry.phone?.basis ?: ContactBasis.NONE).name,
            "website" to entry.website,
            // A description made from the facts is written again by the app, so only real texts are stored.
            "description" to if (ownText) entry.description else "",
            "descriptionOrigin" to entry.descriptionOrigin.name,
            "sourceId" to entry.sourceId,
            "sourceName" to source?.name.orEmpty(),
            "sourceUrl" to entry.sourceRecordUrl.ifBlank { source?.url.orEmpty() },
            "sourceRecordId" to entry.sourceRecordId,
            "licenceRef" to entry.licenceRef,
            "reuse" to entry.reuse.name,
            "quality" to entry.quality.name,
            "collectedOn" to DirectoryDays.toText(entry.importedOnDay),
            "checkedOn" to entry.lastVerifiedOnDay?.let(DirectoryDays::toText).orEmpty(),
            "status" to entry.publication.name,
            "verification" to entry.verification.name,
            "claimStatus" to entry.claim.name,
            "ownerUid" to entry.ownerUserId,
            "ownerVerifiedOn" to entry.ownerVerifiedOnDay?.let(DirectoryDays::toText).orEmpty(),
            "suppressionHashes" to entry.suppressedAs.sorted(),
            "lastAuditId" to entry.lastAuditId
        )
    }

    /** The stored fields that differ between two versions of an entry. */
    fun changes(before: DirectoryEntry, after: DirectoryEntry): Map<String, Any> {
        val old = provider(before)
        return provider(after).filter { (field, value) -> field !in fixedFields && field != "lastAuditId" && old[field] != value }
    }

    /**
     * The stored fields that change when the owner's account is deleted: the same result as
     * [ClaimWorkflow.revoke]. It works on the stored document, because a record that this version of
     * the app cannot read must not keep anybody from leaving.
     */
    fun givenUp(stored: Map<String, Any?>): Map<String, Any> {
        val ownPhone = stored.text("phoneBasis") == ContactBasis.SUPPLIED_BY_BUSINESS.name
        return mapOf(
            "claimStatus" to ClaimStatus.UNCLAIMED.name,
            "ownerUid" to "",
            "ownerVerifiedOn" to "",
            "verification" to VerificationLevel.UNVERIFIED.name,
            "quality" to DataQuality.NOT_REVIEWED.name,
            "phone" to if (ownPhone) "" else stored.text("phone"),
            "phoneBasis" to if (ownPhone) ContactBasis.NONE.name else stored.text("phoneBasis"),
            "website" to "",
            "description" to "",
            "descriptionOrigin" to DescriptionOrigin.NEUTRAL_FACTS.name,
            "serviceArea" to ServiceArea.LOCAL.name,
            "status" to PublicationStatus.RESTRICTED.name,
            "searchKeys" to emptyList<String>()
        ).filter { (field, value) -> stored[field] != value }
    }

    fun entry(id: String, data: Map<String, Any?>): DirectoryEntry? {
        val status = data.enumOf<PublicationStatus>("status") ?: return null
        val collectedOn = DirectoryDays.fromText(data.text("collectedOn")) ?: return null
        val sourceId = data.text("sourceId")
        if (SourceRegistry.byId(sourceId) == null) return null
        val name = data.text("name")
        val city = data.text("city")
        val category = DirectoryQuality.checkCategory(data.text("category"), emptyList()).value?.first
        if (status == PublicationStatus.APPROVED_TO_PUBLISH && (name.isBlank() || city.isBlank() || category == null)) return null

        val phone = DirectoryQuality.checkPhone(
            data.text("phone"), data.enumOf<ContactBasis>("phoneBasis") ?: ContactBasis.NONE
        ).value
        return DirectoryEntry(
            id = id,
            name = name,
            category = category?.name.orEmpty(),
            professions = data.texts("professions").filter { DirectoryProfessions.byId(it) != null },
            city = city,
            district = data.text("district"),
            province = data.text("province"),
            serviceArea = data.enumOf<ServiceArea>("serviceArea") ?: ServiceArea.LOCAL,
            phone = phone,
            website = DirectoryQuality.checkWebsite(data.text("website")).value,
            description = data.text("description"),
            descriptionOrigin = data.enumOf<DescriptionOrigin>("descriptionOrigin") ?: DescriptionOrigin.NEUTRAL_FACTS,
            sourceId = sourceId,
            sourceRecordUrl = data.text("sourceUrl"),
            sourceRecordId = data.text("sourceRecordId"),
            licenceRef = data.text("licenceRef"),
            reuse = data.enumOf<ReusePermission>("reuse") ?: ReusePermission.NOT_CONFIRMED,
            quality = data.enumOf<DataQuality>("quality") ?: DataQuality.NOT_REVIEWED,
            importedOnDay = collectedOn,
            lastVerifiedOnDay = DirectoryDays.fromText(data.text("checkedOn")),
            verification = data.enumOf<VerificationLevel>("verification") ?: VerificationLevel.UNVERIFIED,
            publication = status,
            claim = data.enumOf<ClaimStatus>("claimStatus") ?: ClaimStatus.UNCLAIMED,
            ownerUserId = data.text("ownerUid"),
            ownerVerifiedOnDay = DirectoryDays.fromText(data.text("ownerVerifiedOn")),
            lastAuditId = data.text("lastAuditId"),
            addedOnDay = data.day("createdAt"),
            updatedOnDay = data.day("updatedAt"),
            suppressedAs = data.texts("suppressionHashes").toSet(),
            rating = data.decimal("rating")
        ).withFreshNeutralDescription()
    }

    fun claim(request: ClaimRequest): Map<String, Any> = mapOf(
        "providerId" to request.entryId,
        "providerName" to request.entryName,
        "userId" to request.userId,
        "method" to request.method.name,
        "code" to request.code,
        "role" to request.role,
        "note" to request.note,
        "status" to request.status.name,
        "decisionNote" to request.decisionNote,
        "lastAuditId" to request.lastAuditId
    )

    fun claimRequest(data: Map<String, Any?>): ClaimRequest? {
        return ClaimRequest(
            entryId = data.text("providerId").ifBlank { return null },
            entryName = data.text("providerName"),
            userId = data.text("userId").ifBlank { return null },
            method = data.enumOf<VerificationMethod>("method") ?: return null,
            code = data.text("code"),
            role = data.text("role"),
            note = data.text("note"),
            submittedOnDay = data.day("createdAt") ?: DirectoryDays.today(),
            status = data.enumOf<RequestStatus>("status") ?: return null,
            decidedOnDay = data.day("decidedAt"),
            decisionNote = data.text("decisionNote"),
            lastAuditId = data.text("lastAuditId")
        )
    }

    fun request(request: DirectoryRequest): Map<String, Any> = mapOf(
        "providerId" to request.entryId,
        "providerName" to request.entryName,
        "userId" to request.userId,
        "type" to request.type.name,
        "field" to request.field?.name.orEmpty(),
        "proposedValue" to request.proposedValue,
        "reason" to request.reason?.name.orEmpty(),
        "details" to request.details,
        "status" to request.status.name,
        "decisionNote" to request.decisionNote,
        "lastAuditId" to request.lastAuditId
    )

    fun directoryRequest(data: Map<String, Any?>): DirectoryRequest? {
        return DirectoryRequest(
            entryId = data.text("providerId").ifBlank { return null },
            entryName = data.text("providerName"),
            userId = data.text("userId").ifBlank { return null },
            type = data.enumOf<RequestType>("type") ?: return null,
            field = data.enumOf<CorrectableField>("field"),
            proposedValue = data.text("proposedValue"),
            reason = data.enumOf<RequestReason>("reason"),
            details = data.text("details"),
            submittedOnDay = data.day("createdAt") ?: DirectoryDays.today(),
            status = data.enumOf<RequestStatus>("status") ?: return null,
            decidedOnDay = data.day("decidedAt"),
            decisionNote = data.text("decisionNote"),
            lastAuditId = data.text("lastAuditId")
        )
    }

    fun audit(entry: AuditEntry, changedFields: Collection<String>): Map<String, Any> = mapOf(
        "action" to entry.action.name,
        "providerId" to entry.entryId,
        "requestId" to entry.requestId,
        "actorUid" to entry.actorId,
        "actorRole" to entry.actorRole.name,
        "note" to entry.note,
        "changedFields" to changedFields.sorted()
    )

    private fun Map<String, Any?>.text(field: String): String = (this[field] as? String).orEmpty()

    private fun Map<String, Any?>.decimal(field: String, default: Double = 0.0): Double =
        (this[field] as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: default

    private fun Map<String, Any?>.texts(field: String): List<String> = (this[field] as? List<*>)?.filterIsInstance<String>().orEmpty()

    private fun Map<String, Any?>.day(field: String): Long? =
        (this[field] as? Timestamp)?.let { Math.floorDiv(it.seconds, DAY_MS / 1000) }

    private inline fun <reified T : Enum<T>> Map<String, Any?>.enumOf(field: String): T? {
        val name = text(field)
        return enumValues<T>().firstOrNull { it.name == name }
    }
}

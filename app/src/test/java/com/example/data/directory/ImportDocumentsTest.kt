package com.example.data.directory

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

/**
 * Turns an approved list into the documents the import tool uploads, with the app's own importer,
 * review and document format, so the stored records are exactly what the app expects to read.
 *
 * Set DIRECTORY_IMPORT_DIR to the folder with approved_providers.json to (re)write
 * import_documents.json there. Without it only the invented list below is checked. Nothing here
 * touches the network or Firebase.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImportDocumentsTest {

    private class Documents(val json: JSONObject, val entries: List<DirectoryEntry>)

    private fun documents(list: JSONObject, sha256: String): Documents {
        val batchId = list.getString("batchId")
        val approved = list.getJSONArray("providers").objects()
        val days = approved.map { it.getString("collectedOn") to it.getString("reviewedOn") }.distinct()
        assertEquals("one collection day and one review day per batch", 1, days.size)
        val (collectedOn, reviewedOn) = days.single()
        val reviewDay = DirectoryDays.fromText(reviewedOn)!!

        val result = DirectoryImporter().run(
            records = approved.map(::record), existing = emptyList(), suppressedKeys = emptySet(), today = DirectoryDays.fromText(collectedOn)!!
        )
        assertEquals("every approved record passes the app's own checks", emptyList<Any>(), result.rejected + result.review)
        assertEquals(emptyList<Any>(), result.imported.flatMap { it.issues })

        val entries = result.imported.map { (PublicationReview.approve(it.entry, reviewDay) as WorkflowResult.Done).value }
        assertEquals("the approved list and the app use the same ids", approved.map { it.getString("id") }, entries.map { it.id })

        val records = entries.map { entry ->
            val auditId = "${batchId}_${entry.id}"
            val provider = DirectoryDocument.provider(entry.copy(lastAuditId = auditId)) + ("importBatchId" to batchId)
            val audit = DirectoryDocument.audit(
                AuditEntry(AuditAction.IMPORTED, entry.id, actorId = "", actorRole = AuditRole.IMPORT, note = batchId), changedFields = emptyList()
            )
            JSONObject()
                .put("id", entry.id)
                .put("suppressedIf", JSONArray(entry.suppressionKeys().sorted()))
                .put("provider", JSONObject(provider))
                .put("auditId", auditId)
                .put("audit", JSONObject(audit))
        }
        val batch = mapOf(
            "schemaVersion" to DirectoryDocument.SCHEMA_VERSION,
            "sourceId" to entries.map { it.sourceId }.distinct().single(),
            "sourceRelease" to list.getString("sourceRelease"),
            "collectedOn" to collectedOn,
            "reviewedOn" to reviewedOn,
            "records" to entries.size.toLong(),
            "listSha256" to sha256
        )
        val json = JSONObject()
            .put("database", DirectoryDatabase.ID)
            .put("batchId", batchId)
            .put("batch", JSONObject(batch))
            .put("records", JSONArray(records))
        return Documents(json, entries)
    }

    private fun record(json: JSONObject) = DirectoryImportRecord(
        sourceId = json.getString("sourceId"),
        sourceRecordId = json.getString("sourceRecordId"),
        licenceRef = json.getString("licenceRef"),
        name = json.getString("name"),
        category = json.getString("category"),
        professions = json.getJSONArray("professions").let { ids -> (0 until ids.length()).map(ids::getString) },
        quality = when (json.getString("reviewBasis")) {
            "WEBSITE" -> DataQuality.SERVICE_STATED_ON_WEBSITE
            "NAME" -> DataQuality.SERVICE_STATED_IN_NAME
            else -> DataQuality.NOT_REVIEWED
        },
        city = json.getString("city"),
        district = json.getString("district"),
        phone = json.getString("phone"),
        phoneBasis = ContactBasis.valueOf(json.getString("phoneBasis")),
        website = json.getString("website")
    )

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)

    /** What the app reads back, with the numbers and lists as Firestore returns them. */
    private fun stored(record: JSONObject): Map<String, Any?> {
        val provider = record.getJSONObject("provider")
        return provider.keys().asSequence().associateWith { key ->
            when (val value = provider.get(key)) {
                is JSONArray -> (0 until value.length()).map(value::get)
                is Int -> value.toLong()
                else -> value
            }
        }
    }

    private fun check(documents: Documents) {
        val records = documents.json.getJSONArray("records").objects()
        assertEquals(records.size, records.map { it.getString("id") }.distinct().size)
        records.forEachIndexed { index, record ->
            val entry = documents.entries[index]
            val read = DirectoryDocument.entry(record.getString("id"), stored(record))!!
            val sourcePage = entry.sourceRecordUrl.ifBlank { SourceRegistry.byId(entry.sourceId)!!.url }
            assertEquals(entry.copy(lastAuditId = record.getString("auditId"), sourceRecordUrl = sourcePage), read)
            assertTrue(read.name, read.isVisible && read.verification == VerificationLevel.SOURCE_CHECKED)
            // Nothing an unregistered business could not have: no owner, own text, mobile number or free contact.
            assertTrue(read.name, read.ownerUserId.isEmpty() && read.claim == ClaimStatus.UNCLAIMED && !read.isOwnerVerified)
            assertEquals(read.name, DescriptionOrigin.NEUTRAL_FACTS, read.descriptionOrigin)
            assertTrue(read.name, read.phone == null || read.phone!!.kind == PhoneKind.GEOGRAPHIC)
            val keys = record.getJSONObject("provider").getJSONArray("searchKeys").length()
            assertTrue(read.name, keys in 1..60)
            // The public mark of every one of them: the data may be shown, and nothing is said about the business.
            assertEquals(read.name, listOf(DirectoryBadge.APPROVED), DirectoryRanking.badgesOf(read, ReviewSummary(), read.lastVerifiedOnDay!!))
            val changed = record.getJSONObject("audit").getJSONArray("changedFields").length()
            assertEquals(0, changed)
        }
    }

    @Test
    fun `an approved list becomes documents the app reads back unchanged`() {
        fun provider(number: Int, name: String, phone: String = "", website: String = "") = JSONObject(
            mapOf(
                "id" to "overture-places-r$number", "recordId" to "T-$number", "name" to name, "category" to "PLUMBING_ELECTRIC",
                "city" to "Варна", "district" to "", "province" to "Варна", "phone" to phone,
                "phoneBasis" to if (phone.isEmpty()) "NONE" else "LICENSED_PROVIDER", "website" to website,
                "sourceId" to SourceRegistry.OVERTURE_PLACES, "sourceRecordId" to "r$number", "licenceRef" to "CDLA-Permissive-2.0",
                "collectedOn" to "2026-12-14", "reviewedOn" to "2026-12-15", "reviewBasis" to "WEBSITE"
            )
        ).put("professions", JSONArray(listOf("electrician")))

        val list = JSONObject()
            .put("batchId", "test-batch")
            .put("sourceRelease", "test")
            .put("providers", JSONArray(listOf(provider(1, "Примерна фирма ЕООД", "+35952012734", "https://example.com/"), provider(2, "Друг пример ООД"))))
        val documents = documents(list, "hash")
        check(documents)

        val first = documents.json.getJSONArray("records").getJSONObject(0)
        val provider = first.getJSONObject("provider")
        assertEquals(DirectoryDatabase.ID, documents.json.getString("database"))
        assertEquals("test-batch_overture-places-r1", provider.getString("lastAuditId"))
        assertEquals("test-batch", provider.getString("importBatchId"))
        assertEquals("2026-12-14", provider.getString("collectedOn"))
        assertEquals("2026-12-15", provider.getString("checkedOn"))
        assertFalse("the server sets the times", provider.has("createdAt") || provider.has("updatedAt"))
        assertEquals("IMPORTED", first.getJSONObject("audit").getString("action"))
        assertEquals("record id, phone and website", 3, first.getJSONArray("suppressedIf").length())
        assertEquals("only the record id", 1, documents.json.getJSONArray("records").getJSONObject(1).getJSONArray("suppressedIf").length())
    }

    @Test
    fun `writes the import file when asked to`() {
        val folder = System.getenv("DIRECTORY_IMPORT_DIR")?.let(::File)
        assumeTrue("DIRECTORY_IMPORT_DIR is not set", folder != null)
        val bytes = File(folder!!, "approved_providers.json").readBytes()
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        val documents = documents(JSONObject(String(bytes, Charsets.UTF_8)), sha256)
        check(documents)
        File(folder, "import_documents.json").writeText(documents.json.toString(1) + "\n", Charsets.UTF_8)
        println("${documents.entries.size} records written for batch ${documents.json.getString("batchId")}")
    }
}

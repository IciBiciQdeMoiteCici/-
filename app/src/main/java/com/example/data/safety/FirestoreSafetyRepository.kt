package com.example.data.safety

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.remote.ListingStatus
import com.example.data.remote.MarketplaceDocument
import com.example.data.remote.ServiceListing
import com.example.data.remote.read
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSafetyRepository(private val db: FirebaseFirestore) : SafetyRepository {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    private val reports = db.collection("reports")
    private val logs = db.collection("moderation_logs")
    private val services = db.collection("services")

    private fun blocked(userId: String) = db.collection("users").document(userId).collection("blocked")
    private fun consent(userId: String, version: String) =
        db.collection("users").document(userId).collection("consents").document(version)

    override fun observeBlocked(userId: String): Flow<List<BlockedPerson>> =
        blocked(userId).snapshots()
            .map { found ->
                found.documents
                    .map { BlockedPerson(it.id, it.getTimestamp("createdAt", ServerTimestampBehavior.ESTIMATE)) }
                    .sortedByDescending { it.since ?: Timestamp(0, 0) }
            }
            .explained("observeBlocked")

    override suspend fun block(userId: String, otherId: String) = sendNow("block") {
        it.set(blocked(userId).document(otherId), mapOf("createdAt" to FieldValue.serverTimestamp()))
    }

    override suspend fun unblock(userId: String, otherId: String) = sendNow("unblock") {
        it.delete(blocked(userId).document(otherId))
    }

    override fun observeHasLeft(userId: String): Flow<Boolean> =
        db.collection("publicProfiles").document(userId).snapshots(MetadataChanges.INCLUDE)
            // Without a connection the phone does not know, and then nobody is said to have left.
            .map { !it.exists() && !it.metadata.isFromCache }
            .distinctUntilChanged()
            .explained("observeHasLeft")

    override suspend fun hasAccepted(userId: String, version: String): Boolean = guarded("hasAccepted") {
        consent(userId, version).get().await().exists()
    }

    override suspend fun accept(userId: String, version: String) = sendNow("accept") {
        val terms = consent(userId, version)
        // Accepted on another phone already: the first time counts.
        if (!it.get(terms).exists()) it.set(terms, mapOf("acceptedAt" to FieldValue.serverTimestamp()))
    }

    /* ── Reports ── */

    override suspend fun submitReport(report: ContentReport) = sendNow("submitReport") {
        val target = report.target
        val item = it.get(refOf(target))
        val quote = (item.get(quoteFieldOf(target.type)) as? String).orEmpty()
        if (quote.isEmpty()) throw SafetyConflictException("Това съдържание вече го няма.")
        it.set(
            reports.document(report.id),
            ReportDocument.fields(report, quote) +
                mapOf("createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
        )
    }

    override fun observeMyReports(userId: String): Flow<List<ContentReport>> =
        reports.whereEqualTo("reporterId", userId).found("observeMyReports") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    override suspend fun deleteReport(report: ContentReport) = sendNow("deleteReport") { it.delete(reports.document(report.id)) }

    override fun observeOpenReports(): Flow<List<ContentReport>> =
        reports.whereEqualTo("status", ReportStatus.PENDING.name).found("observeOpenReports") { list ->
            list.sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    private fun Query.found(operation: String, order: (List<ContentReport>) -> List<ContentReport>): Flow<List<ContentReport>> =
        limit(LIST_LIMIT).snapshots()
            .map { found -> order(found.documents.mapNotNull { ReportDocument.report(it.getData(ServerTimestampBehavior.ESTIMATE).orEmpty()) }) }
            .explained(operation)

    override fun observeHiddenListings(): Flow<List<ServiceListing>> =
        services.whereEqualTo("hiddenByModerator", true).limit(LIST_LIMIT).snapshots()
            .map { found -> found.read(MarketplaceDocument::listing).sortedBy { it.title } }
            .explained("observeHiddenListings")

    /* ── Decisions ── */

    override suspend fun save(decision: ModerationDecision) {
        if (decision.action == ModerationAction.LISTING_HIDDEN) checkCanBeHidden(decision.target)
        if (decision.target.type == ReportType.SERVICE_REVIEW) checkIsNotOwnListing(decision)
        sendNow("save") { transaction -> save(transaction, decision) }
    }

    private suspend fun checkCanBeHidden(target: ReportTarget) {
        val listing = read(target.id) ?: return
        if (!listing.exists()) throw SafetyConflictException("Обявата вече е изтрита. Приключете сигнала.")
        if (listing.getBoolean("hiddenByModerator") == true) throw SafetyConflictException("Обявата вече е скрита. Приключете сигнала.")
    }

    /** The report names only the author of the review. Whose listing it is about has to be looked up. */
    private suspend fun checkIsNotOwnListing(decision: ModerationDecision) {
        if (read(decision.target.parentId)?.get("ownerId") == decision.moderatorId) {
            throw SafetyConflictException(ModerationWorkflow.OWN_CASE)
        }
    }

    /** Null for a paused listing of somebody else, which moderators cannot read. That is no reason to stop. */
    private suspend fun read(listingId: String): DocumentSnapshot? = try {
        services.document(listingId).get(Source.SERVER).await()
    } catch (error: FirebaseFirestoreException) {
        if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw error
    }

    private fun save(transaction: Transaction, decision: ModerationDecision) {
        val item = refOf(decision.target)
        val report = decision.report?.let { reports.document(it.id) }

        // Reads come first: the checks must see what is stored now, not what the screen showed.
        if (report != null && transaction.get(report).getString("status") != ReportStatus.PENDING.name) {
            throw SafetyConflictException("Сигналът вече е приключен или изтрит.")
        }
        val stored = when (decision.action) {
            ModerationAction.LISTING_SHOWN, ModerationAction.REVIEW_REMOVED -> transaction.get(item)
            else -> null
        }
        var logged = decision
        var entry = logs.document()
        if (decision.action == ModerationAction.REVIEW_REMOVED) {
            // The entry's ID says which review it was and from when. The rules compare it with the review.
            val written = stored?.getTimestamp("createdAt") ?: throw SafetyConflictException("Отзивът вече го няма. Приключете сигнала.")
            val removal = logs.document("${decision.target.type.name}_${decision.target.id}_${written.toDate().time}")
            if (transaction.get(removal).exists()) {
                // A new review with exactly the time of one that was removed before. Entries are never
                // written twice, so the first one stands for both and this one only closes the report.
                logged = decision.copy(action = ModerationAction.REPORT_CLOSED)
            } else {
                entry = removal
            }
        }
        val logId = entry.id

        when (decision.action) {
            ModerationAction.LISTING_HIDDEN -> transaction.update(
                item,
                mapOf("active" to false, "hiddenByModerator" to true, "hiddenReason" to decision.reason, "moderationId" to logId)
            )
            ModerationAction.LISTING_SHOWN -> {
                if (stored?.getBoolean("hiddenByModerator") != true) throw SafetyConflictException("Обявата вече не е скрита.")
                // As public as its owner had left it.
                val active = ListingStatus.fromKey(stored.getString("listingStatus")) == ListingStatus.ACTIVE
                transaction.update(
                    item,
                    mapOf("active" to active, "hiddenByModerator" to false, "hiddenReason" to "", "moderationId" to logId)
                )
            }
            ModerationAction.REVIEW_REMOVED -> transaction.delete(item)
            ModerationAction.REPORT_REJECTED, ModerationAction.REPORT_CLOSED -> Unit
        }
        if (report != null) {
            val status = if (decision.action == ModerationAction.REPORT_REJECTED) ReportStatus.REJECTED else ReportStatus.APPROVED
            transaction.update(
                report,
                mapOf(
                    "status" to status.name,
                    "decisionNote" to decision.answer,
                    "moderationId" to logId,
                    "decidedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        // Without a report there is nothing to close: the review goes and its first entry stays.
        if (logged.action != ModerationAction.REPORT_CLOSED || report != null) {
            transaction.set(entry, ReportDocument.logEntry(logged) + ("createdAt" to FieldValue.serverTimestamp()))
        }
    }

    private fun refOf(target: ReportTarget): DocumentReference = when (target.type) {
        ReportType.LISTING -> services.document(target.id)
        ReportType.USER -> db.collection("publicProfiles").document(target.id)
        ReportType.MESSAGE -> db.collection("threads").document(target.parentId).collection("messages").document(target.id)
        ReportType.SERVICE_REVIEW -> services.document(target.parentId).collection("reviews").document(target.id)
        ReportType.PROFILE_REVIEW -> db.collection("profileReviews").document(target.id)
    }

    private fun quoteFieldOf(type: ReportType): String = when (type) {
        ReportType.LISTING -> "title"
        ReportType.USER -> "displayName"
        ReportType.MESSAGE -> "text"
        ReportType.SERVICE_REVIEW, ReportType.PROFILE_REVIEW -> "comment"
    }

    /**
     * Without a connection a plain write waits silently and may be sent days later. A transaction
     * gives up after a few seconds, so the person learns that nothing was sent.
     */
    private suspend fun sendNow(operation: String, write: (Transaction) -> Unit) = guarded<Unit>(operation) {
        db.runTransaction { transaction -> write(transaction) }.await()
    }

    private suspend fun <T> guarded(operation: String, block: suspend () -> T): T = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        throw explain(operation, error)
    }

    private fun <T> Flow<T>.explained(operation: String): Flow<T> = catch { throw explain(operation, it) }

    /** The log names the operation and the error code only: no person, text or account. */
    private fun explain(operation: String, error: Throwable): Throwable {
        val causes = generateSequence(error) { it.cause }.take(8).toList()
        causes.filterIsInstance<SafetyConflictException>().firstOrNull()?.let { return it }
        val firestore = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull() ?: return error
        Log.w(TAG, "$operation: ${firestore.code}")
        return if (firestore.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) SafetyRefusedException(firestore) else firestore
    }

    private companion object {
        const val TAG = "Safety"

        /** The security rules refuse lists longer than this. */
        const val LIST_LIMIT = 50L
    }
}

/** Translates between the app's models and the stored documents. The times are set by the server. */
internal object ReportDocument {

    fun fields(report: ContentReport, quote: String): Map<String, Any> = mapOf(
        "reporterId" to report.reporterId,
        "targetType" to report.target.type.name,
        "targetId" to report.target.id,
        "parentId" to report.target.parentId,
        "targetOwnerId" to report.target.ownerId,
        "quote" to quote,
        "reason" to report.reason.name,
        "details" to report.details,
        "status" to ReportStatus.PENDING.name,
        "decisionNote" to "",
        "moderationId" to ""
    )

    /** A report with an unknown kind, reason or status is skipped instead of being shown half-right. */
    fun report(data: Map<String, Any?>): ContentReport? {
        val type = ReportType.entries.firstOrNull { it.name == data.text("targetType") } ?: return null
        return ContentReport(
            target = ReportTarget(type, data.text("targetId"), data.text("parentId"), data.text("targetOwnerId"), data.text("quote")),
            reporterId = data.text("reporterId").ifBlank { return null },
            reason = ReportReason.entries.firstOrNull { it.name == data.text("reason") } ?: return null,
            details = data.text("details"),
            status = ReportStatus.entries.firstOrNull { it.name == data.text("status") } ?: return null,
            decisionNote = data.text("decisionNote"),
            createdAt = data["createdAt"] as? Timestamp
        )
    }

    fun logEntry(decision: ModerationDecision): Map<String, Any> = mapOf(
        "action" to decision.action.name,
        "targetType" to decision.target.type.name,
        "targetId" to decision.target.id,
        "parentId" to decision.target.parentId,
        "targetOwnerId" to decision.target.ownerId,
        "reportId" to decision.report?.id.orEmpty(),
        "actorUid" to decision.moderatorId,
        "note" to decision.reason
    )

    private fun Map<String, Any?>.text(field: String): String = (this[field] as? String).orEmpty()
}

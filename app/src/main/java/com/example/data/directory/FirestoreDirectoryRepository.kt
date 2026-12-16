package com.example.data.directory

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * The directory's own connection, always to [DirectoryDatabase]. It touches only the collections in
 * [DirectoryCollections]; listings, chats, orders and profiles stay with the marketplace repository.
 */
class FirestoreDirectoryRepository(
    private val db: FirebaseFirestore = DirectoryDatabase.open()
) : DirectoryRepository {

    private val providers = db.collection(DirectoryCollections.PROVIDERS)
    private val claims = db.collection(DirectoryCollections.CLAIMS)
    private val requests = db.collection(DirectoryCollections.REQUESTS)

    private fun approved(): Query = providers.whereEqualTo("status", PublicationStatus.APPROVED_TO_PUBLISH.name)

    override suspend fun find(keys: List<String>, limit: Int, after: PageCursor?): DirectoryPage = guarded("find") {
        if (keys.isEmpty()) return@guarded DirectoryPage(emptyList(), null)
        val matching = if (keys.size == 1) {
            approved().whereArrayContains("searchKeys", keys.first())
        } else {
            approved().whereArrayContainsAny("searchKeys", keys)
        }
        var query = matching.orderBy("sortName").orderBy(FieldPath.documentId())
        if (after != null) query = query.startAfter(after.sortName, after.id)
        // One more than asked for, to know whether there is another page.
        val answer = query.limit(limit + 1L).get().await().orOffline()
        val documents = answer.documents
        val page = documents.take(limit)
        DirectoryPage(
            entries = page.mapNotNull { it.toEntry() },
            next = page.lastOrNull()?.takeIf { documents.size > limit }?.let { PageCursor(it.getString("sortName").orEmpty(), it.id) },
            fromCache = answer.metadata.isFromCache
        )
    }

    override suspend fun findRemote(limit: Int): List<DirectoryEntry> = guarded("findRemote") {
        approved()
            .whereIn("serviceArea", listOf(ServiceArea.REMOTE.name, ServiceArea.NATIONWIDE.name))
            .limit(limit.toLong()).get().await().orOffline()
            .documents.mapNotNull { it.toEntry() }
            .sortedBy { DirectorySearch.sortName(it.name) }
    }

    override fun observeEntry(id: String): Flow<DirectoryEntry?> =
        providers.document(id).snapshots()
            .map { if (it.exists()) it.toEntry() else if (it.metadata.isFromCache) throw offline() else null }
            .explained("observeEntry")

    override fun observeMyClaims(userId: String): Flow<List<ClaimRequest>> =
        claims.whereEqualTo("userId", userId).limit(LIST_LIMIT).snapshots()
            .map { it.mapFields(DirectoryDocument::claimRequest).sortedByDescending(ClaimRequest::submittedOnDay) }
            .explained("observeMyClaims")

    override fun observeMyRequests(userId: String): Flow<List<DirectoryRequest>> =
        requests.whereEqualTo("userId", userId).limit(LIST_LIMIT).snapshots()
            .map { it.mapFields(DirectoryDocument::directoryRequest).sortedByDescending(DirectoryRequest::submittedOnDay) }
            .explained("observeMyRequests")

    override suspend fun submitClaim(request: ClaimRequest) = sendNow("submitClaim") {
        it.set(claims.document(request.id), DirectoryDocument.claim(request) + newTimes())
    }

    override suspend fun submitRequest(request: DirectoryRequest) = sendNow("submitRequest") {
        it.set(requests.document(request.id), DirectoryDocument.request(request) + newTimes())
    }

    override suspend fun withdraw(claim: ClaimRequest) = sendNow("withdrawClaim") { it.delete(claims.document(claim.id)) }

    override suspend fun withdraw(request: DirectoryRequest) = sendNow("withdrawRequest") { it.delete(requests.document(request.id)) }

    override suspend fun eraseAllOf(userId: String) = guarded<Unit>("eraseAllOf") {
        while (true) {
            val sent = claims.whereEqualTo("userId", userId).limit(LIST_LIMIT).get(Source.SERVER).await().documents
            if (sent.isEmpty()) break
            sent.forEach { eraseClaim(it, userId) }
        }
        while (true) {
            val sent = requests.whereEqualTo("userId", userId).limit(LIST_LIMIT).get(Source.SERVER).await().documents
            if (sent.isEmpty()) break
            db.runTransaction { transaction -> sent.forEach { transaction.delete(it.reference) } }.await()
        }
    }

    /** An approved claim can go only together with the management of the business. */
    private suspend fun eraseClaim(claim: DocumentSnapshot, userId: String) {
        val auditRef = db.collection(DirectoryCollections.AUDIT).document()
        db.runTransaction { transaction ->
            val managed = claim.getString("providerId")
                ?.takeIf { it.isNotBlank() && claim.getString("status") == RequestStatus.APPROVED.name }
                ?.let { readIfAllowed(transaction, providers.document(it)) }
                ?.takeIf { it.getString("ownerUid") == userId }
            if (managed != null) {
                val fields = DirectoryDocument.givenUp(managed.data.orEmpty())
                transaction.update(
                    managed.reference,
                    fields + mapOf("lastAuditId" to auditRef.id, "updatedAt" to FieldValue.serverTimestamp())
                )
                val audit = AuditEntry(AuditAction.OWNERSHIP_GIVEN_UP, managed.id, userId, AuditRole.OWNER)
                transaction.set(
                    auditRef,
                    DirectoryDocument.audit(audit, fields.keys) + ("createdAt" to FieldValue.serverTimestamp())
                )
            }
            transaction.delete(claim.reference)
        }.await()
    }

    /** The owner of a business can always read it, so a refusal means that somebody else manages it now. */
    private fun readIfAllowed(transaction: Transaction, document: DocumentReference): DocumentSnapshot? = try {
        transaction.get(document)
    } catch (error: FirebaseFirestoreException) {
        if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw error
    }

    override suspend fun isModerator(userId: String): Boolean = guarded("isModerator") {
        userId.isNotBlank() && db.collection(DirectoryCollections.MODERATORS).document(userId).get().await().exists()
    }

    override fun observeOpenClaims(): Flow<List<ClaimRequest>> =
        claims.whereEqualTo("status", RequestStatus.PENDING.name).limit(LIST_LIMIT).snapshots()
            .map { it.mapFields(DirectoryDocument::claimRequest).sortedBy(ClaimRequest::submittedOnDay) }
            .explained("observeOpenClaims")

    override fun observeOpenRequests(): Flow<List<DirectoryRequest>> =
        requests.whereEqualTo("status", RequestStatus.PENDING.name).limit(LIST_LIMIT).snapshots()
            .map { it.mapFields(DirectoryDocument::directoryRequest).sortedBy(DirectoryRequest::submittedOnDay) }
            .explained("observeOpenRequests")

    override fun observeHiddenEntries(): Flow<List<DirectoryEntry>> =
        providers.whereIn("status", listOf(PublicationStatus.RESTRICTED.name, PublicationStatus.PENDING_REVIEW.name))
            .limit(LIST_LIMIT).snapshots()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toEntry() } }
            .explained("observeHiddenEntries")

    override suspend fun save(change: DirectoryChange) = guarded<Unit>("save") {
        val auditRef = db.collection(DirectoryCollections.AUDIT).document()
        val fields = if (change.before != null && change.after != null) {
            DirectoryDocument.changes(change.before, change.after)
        } else {
            emptyMap()
        }
        if (fields.isEmpty() && change.claim == null && change.request == null) return@guarded
        db.runTransaction { transaction ->
            val entry = change.before?.takeIf { fields.isNotEmpty() }
            val providerRef = entry?.let { providers.document(it.id) }
            val decided = listOfNotNull(
                change.claim?.let { Triple(claims.document(it.id), it.status, it.decisionNote) },
                change.request?.let { Triple(requests.document(it.id), it.status, it.decisionNote) }
            )
            // Reads come first: both checks must see what is stored now, not what the screen showed.
            if (entry != null && providerRef != null && transaction.get(providerRef).getString("lastAuditId").orEmpty() != entry.lastAuditId) {
                throw DirectoryConflictException()
            }
            decided.forEach { (ref, _, _) ->
                if (transaction.get(ref).getString("status") != RequestStatus.PENDING.name) throw DirectoryConflictException()
            }
            val ended = change.endedClaimId?.let(claims::document)
                ?.takeIf { transaction.get(it).getString("status") == RequestStatus.APPROVED.name }
            if (providerRef != null) {
                transaction.update(
                    providerRef,
                    fields + mapOf("lastAuditId" to auditRef.id, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            (decided + listOfNotNull(ended?.let { Triple(it, RequestStatus.REJECTED, ENDED_NOTE) })).forEach { (ref, status, note) ->
                transaction.update(
                    ref,
                    mapOf(
                        "status" to status.name,
                        "decisionNote" to note,
                        "lastAuditId" to auditRef.id,
                        "decidedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            transaction.set(
                auditRef,
                DirectoryDocument.audit(change.audit, fields.keys) + ("createdAt" to FieldValue.serverTimestamp())
            )
        }.await()
    }

    /**
     * Without a connection a plain write waits silently and may be sent days later. A transaction
     * gives up after a few seconds, so the person learns that nothing was sent.
     */
    private suspend fun sendNow(operation: String, write: (Transaction) -> Unit) = guarded<Unit>(operation) {
        db.runTransaction { transaction -> write(transaction) }.await()
    }

    private fun newTimes(): Map<String, Any> =
        mapOf("createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())

    /** Without a connection Firestore answers a search with an empty list. That is not "nothing found". */
    private fun QuerySnapshot.orOffline(): QuerySnapshot = if (isEmpty && metadata.isFromCache) throw offline() else this

    private fun offline() = FirebaseFirestoreException("UNAVAILABLE: offline", FirebaseFirestoreException.Code.UNAVAILABLE)

    private fun DocumentSnapshot.toEntry(): DirectoryEntry? =
        DirectoryDocument.entry(id, getData(ServerTimestampBehavior.ESTIMATE).orEmpty())

    private fun <T : Any> QuerySnapshot.mapFields(read: (Map<String, Any?>) -> T?): List<T> =
        documents.mapNotNull { read(it.getData(ServerTimestampBehavior.ESTIMATE).orEmpty()) }

    private suspend fun <T> guarded(operation: String, block: suspend () -> T): T = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        throw explain(operation, error)
    }

    private fun <T> Flow<T>.explained(operation: String): Flow<T> = catch { throw explain(operation, it) }

    /** The log names the operation and the error code only: no record, person or account. */
    private fun explain(operation: String, error: Throwable): Throwable {
        val causes = generateSequence(error) { it.cause }.take(8).toList()
        causes.filterIsInstance<DirectoryConflictException>().firstOrNull()?.let { return it }
        val firestore = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull() ?: return error
        Log.w(TAG, "$operation: ${firestore.code}")
        return if (firestore.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) DirectoryUnavailableException(firestore) else firestore
    }

    private companion object {
        const val TAG = "Directory"
        const val ENDED_NOTE = "Вече не управлявате този запис."

        /** The security rules refuse lists longer than this. */
        const val LIST_LIMIT = 50L
    }
}

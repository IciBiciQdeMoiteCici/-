package com.example.data.directory

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * A stand-in for the database that answers like the real one: searches find only approved records,
 * and a decision on something already decided is refused. All businesses in the tests are invented.
 */
class FakeDirectory(
    entries: List<DirectoryEntry> = emptyList(),
    private val moderators: Set<String> = emptySet()
) : DirectoryRepository {

    val entries = MutableStateFlow(entries)
    val claims = MutableStateFlow(emptyList<ClaimRequest>())
    val requests = MutableStateFlow(emptyList<DirectoryRequest>())
    val audit = mutableListOf<AuditEntry>()

    /** The search keys of every query, in order. */
    val asked = mutableListOf<List<String>>()

    /** Thrown by every call while set, as when the rules refuse or the connection is lost. */
    var failure: Exception? = null

    /** True as when the phone has no connection and answers from what it saved. */
    var fromCache = false

    fun entry(id: String): DirectoryEntry = entries.value.first { it.id == id }

    private fun <T> answer(value: () -> T): T = failure?.let { throw it } ?: value()

    override suspend fun find(keys: List<String>, limit: Int, after: PageCursor?): DirectoryPage = answer {
        asked += keys
        val found = entries.value
            .filter { entry -> DirectorySearch.keysOf(entry).any { it in keys } }
            .sortedWith(compareBy({ DirectorySearch.sortName(it.name) }, { it.id }))
            .filter { after == null || DirectorySearch.sortName(it.name) > after.sortName }
        val page = found.take(limit)
        DirectoryPage(page, page.lastOrNull()?.takeIf { found.size > limit }?.let { PageCursor(DirectorySearch.sortName(it.name), it.id) }, fromCache)
    }

    override suspend fun findRemote(limit: Int) = answer { entries.value.filter { it.isVisible && it.serviceArea != ServiceArea.LOCAL } }

    override fun observeEntry(id: String): Flow<DirectoryEntry?> = entries.map { all -> answer { all.firstOrNull { it.id == id } } }
    override fun observeMyClaims(userId: String) = claims.map { all -> answer { all.filter { it.userId == userId } } }
    override fun observeMyRequests(userId: String) = requests.map { all -> answer { all.filter { it.userId == userId } } }

    override suspend fun submitClaim(request: ClaimRequest) = answer {
        claims.value = claims.value.filter { it.id != request.id } + request
    }

    override suspend fun submitRequest(request: DirectoryRequest) = answer {
        requests.value = requests.value.filter { it.id != request.id } + request
    }

    override suspend fun withdraw(claim: ClaimRequest) = answer { claims.value = claims.value.filter { it.id != claim.id } }
    override suspend fun withdraw(request: DirectoryRequest) = answer { requests.value = requests.value.filter { it.id != request.id } }

    override suspend fun eraseAllOf(userId: String) = answer {
        entries.value = entries.value.map { entry ->
            if (entry.ownerUserId == userId) (ClaimWorkflow.revoke(entry) as WorkflowResult.Done).value else entry
        }
        claims.value = claims.value.filter { it.userId != userId }
        requests.value = requests.value.filter { it.userId != userId }
    }

    override suspend fun isModerator(userId: String) = answer { userId in moderators }
    override fun observeOpenClaims() = claims.map { all -> answer { all.filter { it.status == RequestStatus.PENDING } } }
    override fun observeOpenRequests() = requests.map { all -> answer { all.filter { it.status == RequestStatus.PENDING } } }
    override fun observeHiddenEntries() = entries.map { all ->
        answer { all.filter { it.publication == PublicationStatus.RESTRICTED || it.publication == PublicationStatus.PENDING_REVIEW } }
    }

    override suspend fun save(change: DirectoryChange) = answer {
        val stillOpen = listOfNotNull(
            change.claim?.let { claim -> claims.value.first { it.id == claim.id }.status },
            change.request?.let { request -> requests.value.first { it.id == request.id }.status }
        )
        if (stillOpen.any { it != RequestStatus.PENDING }) throw DirectoryConflictException()
        change.after?.let { after -> entries.value = entries.value.map { if (it.id == after.id) after else it } }
        claims.value = claims.value.map { stored ->
            when (stored.id) {
                change.claim?.id -> change.claim!!
                change.endedClaimId -> stored.copy(status = RequestStatus.REJECTED)
                else -> stored
            }
        }
        requests.value = requests.value.map { if (it.id == change.request?.id) change.request!! else it }
        audit += change.audit
    }
}

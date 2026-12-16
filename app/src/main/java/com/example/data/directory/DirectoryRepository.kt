package com.example.data.directory

import kotlinx.coroutines.flow.Flow

/** The database refused the request: the record is hidden, the person is signed out, or older security rules are live. */
class DirectoryUnavailableException(cause: Throwable? = null) : Exception("The directory is not available", cause)

/** Somebody else changed the record first. Nothing was saved. */
class DirectoryConflictException : Exception("Записът беше променен междувременно. Отворете го отново и опитайте пак.")

/** Where the next page of a list starts. */
data class PageCursor(val sortName: String, val id: String)

data class DirectoryPage(
    val entries: List<DirectoryEntry>,
    val next: PageCursor?,
    /** Without a connection the answer comes from what the phone has saved, and may be old. */
    val fromCache: Boolean = false
)

/**
 * One decision or edit. The entry, the claim or request it answers and the audit record are saved
 * together or not at all.
 */
data class DirectoryChange(
    val before: DirectoryEntry? = null,
    val after: DirectoryEntry? = null,
    val claim: ClaimRequest? = null,
    val request: DirectoryRequest? = null,
    /** The approved claim that ends because its author no longer manages the entry. */
    val endedClaimId: String? = null,
    val audit: AuditEntry
)

/** Everything the app does with the directory's stored data. */
interface DirectoryRepository {

    /** Approved businesses that carry any of [keys], by name. See [DirectorySearch]. */
    suspend fun find(keys: List<String>, limit: Int, after: PageCursor? = null): DirectoryPage

    /** Approved businesses whose owners said they work online or in the whole country. */
    suspend fun findRemote(limit: Int): List<DirectoryEntry>

    /** One business, live. Null when it does not exist or may not be shown to this person. */
    fun observeEntry(id: String): Flow<DirectoryEntry?>

    fun observeMyClaims(userId: String): Flow<List<ClaimRequest>>
    fun observeMyRequests(userId: String): Flow<List<DirectoryRequest>>
    suspend fun submitClaim(request: ClaimRequest)
    suspend fun submitRequest(request: DirectoryRequest)

    /** Deletes the person's own request, so nothing they wrote has to stay. Approved claims stay. */
    suspend fun withdraw(claim: ClaimRequest)
    suspend fun withdraw(request: DirectoryRequest)

    /**
     * For somebody whose account is being deleted: takes back the businesses they manage and deletes
     * everything they ever sent to the directory. Such a business is hidden until a moderator has checked it.
     */
    suspend fun eraseAllOf(userId: String)

    suspend fun isModerator(userId: String): Boolean
    fun observeOpenClaims(): Flow<List<ClaimRequest>>
    fun observeOpenRequests(): Flow<List<DirectoryRequest>>

    /** Entries that are hidden during a check or wait for a first review. Moderators only. */
    fun observeHiddenEntries(): Flow<List<DirectoryEntry>>

    suspend fun save(change: DirectoryChange)
}

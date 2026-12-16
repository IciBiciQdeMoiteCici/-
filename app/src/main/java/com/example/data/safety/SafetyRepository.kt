package com.example.data.safety

import com.example.data.remote.ServiceListing
import kotlinx.coroutines.flow.Flow

/**
 * The database refused the request: the item is gone, it is not this person's to change, or older
 * security rules are live.
 */
class SafetyRefusedException(cause: Throwable? = null) : Exception("The database refused the request", cause)

/** The item has changed or disappeared meanwhile. Nothing was saved. [message] can be shown. */
class SafetyConflictException(override val message: String) : Exception(message)

/** Reports, moderation, blocked people and accepted terms. Each of them is stored only through here. */
interface SafetyRepository {

    /* Blocked people: only the person sees their own list. */

    fun observeBlocked(userId: String): Flow<List<BlockedPerson>>
    suspend fun block(userId: String, otherId: String)
    suspend fun unblock(userId: String, otherId: String)

    /** True only when the server says that this person has no profile any more. */
    fun observeHasLeft(userId: String): Flow<Boolean>

    /* Terms of use */

    suspend fun hasAccepted(userId: String, version: String): Boolean
    suspend fun accept(userId: String, version: String)

    /* Reports */

    /** Reads the item once more and quotes what it says now. */
    suspend fun submitReport(report: ContentReport)
    fun observeMyReports(userId: String): Flow<List<ContentReport>>

    /** Deletes the person's own report, waiting or answered. */
    suspend fun deleteReport(report: ContentReport)

    /* Moderators only. The security rules check the role. */

    fun observeOpenReports(): Flow<List<ContentReport>>
    fun observeHiddenListings(): Flow<List<ServiceListing>>
    suspend fun save(decision: ModerationDecision)
}

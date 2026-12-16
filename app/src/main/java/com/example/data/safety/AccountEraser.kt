package com.example.data.safety

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.directory.DirectoryRepository
import com.example.data.directory.DirectoryUnavailableException
import com.example.data.directory.FirestoreDirectoryRepository
import com.example.data.remote.OrderStatus
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

/** What the person sees while their data is being deleted, in this order. */
enum class ErasureStep(val label: String) {
    LISTINGS("Обяви и отзивите под тях"),
    PEOPLE("Чатове, съобщения и името ви в поръчките"),
    REVIEWS("Отзиви от вас и за вас"),
    DIRECTORY("Заявки и управление на фирми в каталога"),
    PRIVATE("Известия, любими и настройки")
}

/** The deletion of this account has begun and has to be finished. Nothing else may be done with it. */
class AccountBeingDeletedException : Exception("The account is being deleted")

/** Deletes one person's data. See docs/ACCOUNT_DELETION_IMPACT_ANALYSIS.md for what goes and what stays. */
interface AccountEraser {

    /**
     * The point of no return. The profile disappears and a note says that the account is being deleted,
     * both in one step. From then on the security rules let this person delete their chats and take their
     * name out of orders, and nobody can bring the account back.
     */
    suspend fun begin(userId: String)

    /** Deletes everything else. Can be repeated after an interruption and goes on where it stopped. */
    suspend fun erase(userId: String, onStep: (ErasureStep) -> Unit)
}

/**
 * Every search asks the server, not the phone's copy, and every deletion is a transaction, which fails
 * without a connection instead of waiting silently. So nothing is reported as deleted that is not.
 */
class FirestoreAccountEraser(
    private val db: FirebaseFirestore,
    private val directory: DirectoryRepository
) : AccountEraser {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)),
        FirestoreDirectoryRepository()
    )

    private val services = db.collection("services")
    private val orders = db.collection("orders")
    private val threads = db.collection("threads")
    private val users = db.collection("users")

    private fun note(userId: String) = db.collection("account_deletions").document(userId)

    override suspend fun begin(userId: String) = guarded("begin") {
        db.runTransaction { transaction ->
            val note = note(userId)
            if (!transaction.get(note).exists()) {
                transaction.delete(db.collection("publicProfiles").document(userId))
                transaction.delete(users.document(userId))
                transaction.set(note, mapOf("startedAt" to FieldValue.serverTimestamp()))
            }
        }.await()
        Unit
    }

    override suspend fun erase(userId: String, onStep: (ErasureStep) -> Unit) = guarded("erase") {
        var pause = FIRST_PAUSE_MS
        while (true) {
            try {
                eraseOnce(userId, onStep)
                return@guarded
            } catch (error: Exception) {
                // A second phone of the same person may be deleting the same things. The database refuses
                // to delete what is already gone, so look again at what is left.
                if (!isRefusal(error) || pause > LAST_PAUSE_MS) throw error
                delay(pause)
                pause *= 2
            }
        }
    }

    private suspend fun eraseOnce(userId: String, onStep: (ErasureStep) -> Unit) {
        // Listings first: without them nobody can place a new order with this person.
        onStep(ErasureStep.LISTINGS)
        eraseListings(userId)
        onStep(ErasureStep.PEOPLE)
        erasePeople(userId)
        onStep(ErasureStep.REVIEWS)
        eraseProfileReviews(userId)
        onStep(ErasureStep.DIRECTORY)
        directory.eraseAllOf(userId)
        onStep(ErasureStep.PRIVATE)
        deleteAll(db.collection("reports").whereEqualTo("reporterId", userId))
        for (name in PRIVATE_LISTS) deleteAll(users.document(userId).collection(name))
        finish(userId)
    }

    private suspend fun eraseListings(userId: String) {
        while (true) {
            val listing = services.whereEqualTo("ownerId", userId).limit(1).now().firstOrNull() ?: return
            // Down first: nobody may delete the reviews under a listing that other people still see.
            if (listing.get("active") != false) {
                db.runTransaction { transaction -> transaction.update(listing.reference, "active", false) }.await()
            }
            val reviews = listing.reference.collection("reviews").whereGreaterThanOrEqualTo("rating", 1)
            do {
                val page = reviews.limit(REVIEWS_AT_ONCE).now()
                val last = page.size < REVIEWS_AT_ONCE
                db.runTransaction { transaction ->
                    page.forEach { transaction.delete(it.reference) }
                    if (last) transaction.delete(listing.reference)
                }.await()
            } while (!last)
        }
    }

    /** Chats and orders, together with what the person left in other people's inboxes. */
    private suspend fun erasePeople(userId: String) {
        val done = mutableSetOf<String>()
        val reviewedListings = mutableSetOf<String>()
        while (true) {
            val chats = threads.whereArrayContains("participantUids", userId).limit(AT_ONCE).now()
            val open = orders.whereArrayContains("participantUids", userId).limit(AT_ONCE).now()
            if (chats.isEmpty() && open.isEmpty()) return

            // Their inboxes first: once the chat and the order are gone, nothing says who the others were.
            (chats + open).flatMap { it.others(userId) }.filter { it != DeletedPerson.ID && done.add(it) }.forEach { otherId ->
                deleteAll(users.document(otherId).collection("notifications").whereEqualTo("senderId", userId))
            }
            chats.forEach { eraseChat(it.reference, userId) }
            for (order in open) {
                val listing = if (order.text("buyerId") == userId) order.text("serviceId") else ""
                if (listing.isNotBlank() && reviewedListings.add(listing)) eraseOwnReviews(listing, userId)
                leave(order, userId)
            }
        }
    }

    private suspend fun eraseChat(chat: DocumentReference, userId: String) {
        val messages = chat.collection("messages").whereArrayContains("participantUids", userId)
        do {
            val page = messages.limit(AT_ONCE).now()
            val last = page.size < AT_ONCE
            db.runTransaction { transaction ->
                page.forEach { transaction.delete(it.reference) }
                if (last) transaction.delete(chat)
            }.await()
        } while (!last)
        // One that arrived in the last moment. After the chat is gone, nobody can add another one.
        deleteAll(messages)
    }

    private suspend fun eraseOwnReviews(listingId: String, userId: String) {
        services.document(listingId).collection("reviews").whereGreaterThanOrEqualTo("rating", 1).now()
            .filter { it.text("authorId") == userId }
            .deleteTogether(AT_ONCE)
    }

    /** The other person keeps the order as a record, without the name, the ID and the text of this one. */
    private suspend fun leave(order: DocumentSnapshot, userId: String) {
        db.runTransaction { transaction ->
            // Read again: the other person may have finished the order or left at the same time.
            val now = transaction.get(order.reference)
            if (!now.exists()) return@runTransaction
            val others = now.others(userId)
            if (DeletedPerson.ID in others) {
                transaction.delete(order.reference)
                return@runTransaction
            }
            val person = if (now.text("sellerId") == userId) {
                mapOf("sellerId" to DeletedPerson.ID, "sellerName" to DeletedPerson.NAME)
            } else {
                mapOf("buyerId" to DeletedPerson.ID, "buyerName" to DeletedPerson.NAME, "requirements" to DeletedPerson.TEXT)
            }
            val done = now.text("status") == OrderStatus.COMPLETED.name
            transaction.update(
                order.reference,
                person + mapOf(
                    "participantUids" to others + DeletedPerson.ID,
                    "status" to (if (done) OrderStatus.COMPLETED else OrderStatus.CANCELLED).name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
    }

    private suspend fun eraseProfileReviews(userId: String) {
        db.collection("profileReviews").whereGreaterThanOrEqualTo("rating", 1).now()
            .filter { it.text("targetUserId") == userId || it.text("authorId") == userId }
            .deleteTogether(AT_ONCE)
    }

    private suspend fun finish(userId: String) {
        db.runTransaction { transaction ->
            if (transaction.get(note(userId)).getTimestamp("finishedAt") == null) {
                transaction.update(note(userId), "finishedAt", FieldValue.serverTimestamp())
            }
        }.await()
    }

    private suspend fun deleteAll(query: Query) {
        while (true) {
            val page = query.limit(AT_ONCE).now()
            if (page.isEmpty()) return
            page.deleteTogether(AT_ONCE)
        }
    }

    private suspend fun List<DocumentSnapshot>.deleteTogether(atOnce: Long) {
        for (page in chunked(atOnce.toInt())) {
            db.runTransaction { transaction -> page.forEach { transaction.delete(it.reference) } }.await()
        }
    }

    private suspend fun Query.now(): List<DocumentSnapshot> = get(Source.SERVER).await().documents

    private fun DocumentSnapshot.others(userId: String): List<String> =
        (get("participantUids") as? List<*>).orEmpty().filterIsInstance<String>().filter { it != userId }

    /**
     * Empty if it is missing or not a text, where [DocumentSnapshot.getString] would fail. Other people write
     * into shared orders and chats too, and nothing they write may stop a deletion.
     */
    private fun DocumentSnapshot.text(field: String): String = (get(field) as? String).orEmpty()

    private fun isRefusal(error: Throwable): Boolean = generateSequence(error) { it.cause }.take(8).any {
        it is DirectoryUnavailableException || (it is FirebaseFirestoreException && it.code in REFUSALS)
    }

    /** The log names the step and the error code only: no person or text. */
    private suspend fun <T> guarded(operation: String, block: suspend () -> T): T = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        val firestore = generateSequence<Throwable>(error) { it.cause }.take(8).filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        Log.w(TAG, "$operation: ${firestore?.code ?: error::class.java.simpleName}")
        throw if (isRefusal(error)) SafetyRefusedException(error) else firestore ?: error
    }

    private companion object {
        const val TAG = "AccountDeletion"

        /**
         * The security rules may look up 20 other documents for one transaction. Deleting a message needs
         * one, deleting a review under an own listing needs two.
         */
        const val AT_ONCE = 20L
        const val REVIEWS_AT_ONCE = 9L

        /** The second one is the answer to a change of something that another phone has deleted meanwhile. */
        val REFUSALS = setOf(FirebaseFirestoreException.Code.PERMISSION_DENIED, FirebaseFirestoreException.Code.NOT_FOUND)

        const val FIRST_PAUSE_MS = 1_000L
        const val LAST_PAUSE_MS = 8_000L

        val PRIVATE_LISTS = listOf("notifications", "favorites", "fcmTokens", "blocked", "consents")
    }
}

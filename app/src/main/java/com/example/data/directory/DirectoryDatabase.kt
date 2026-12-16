package com.example.data.directory

import com.google.firebase.firestore.FirebaseFirestore

/**
 * The only database the business directory may use: the project's named AI Studio database.
 *
 * The directory never opens the project's "(default)" database and has no fallback to it or to any
 * other database. If this one cannot be reached, the directory shows an error.
 */
object DirectoryDatabase {

    /** The exact ID from the Firebase console, checked on 15 December 2026. */
    const val ID = "ai-studio-android-04d6b6ff-2aa4-415d-a84c-0f8aecbd6f02"

    /** Refuses every other ID, the default database included, before a connection is opened. */
    fun requireDirectoryId(id: String): String {
        require(id == ID) { "The directory may use only its own named database" }
        return id
    }

    fun open(): FirebaseFirestore = FirebaseFirestore.getInstance(requireDirectoryId(ID))
}

/** The directory's own collections. It reads and writes nothing else. */
object DirectoryCollections {
    const val PROVIDERS = "directory_providers"
    const val CLAIMS = "directory_claim_requests"

    /** Corrections, objections, removal requests and reports. */
    const val REQUESTS = "directory_moderation"
    const val AUDIT = "directory_audit_logs"
    const val IMPORT_BATCHES = "directory_import_batches"

    /** One document per moderator, named by user id. Added only by the app's owner, in the Firebase console. */
    const val MODERATORS = "directory_moderators"

    val all = listOf(PROVIDERS, CLAIMS, REQUESTS, AUDIT, IMPORT_BATCHES, MODERATORS)
}

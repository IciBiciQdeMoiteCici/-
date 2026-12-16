package com.example.data.safety

/** What this phone remembers about accepted terms, so that asking costs nothing at the next start. */
interface TermsMemory {
    suspend fun remembersTerms(userId: String, version: String): Boolean
    suspend fun rememberTerms(userId: String, version: String)
}

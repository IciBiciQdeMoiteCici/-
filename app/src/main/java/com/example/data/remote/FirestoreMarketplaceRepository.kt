package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.safety.AccountBeingDeletedException
import com.example.data.safety.DeletedPerson
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class FirestoreMarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Потребителят трябва да е влязъл с Google акаунт.")

    private fun <T> Flow<T>.wrapFirestoreCatch(
        operationType: OperationType,
        path: String,
        expectedUid: String?
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw firestoreError ?: error
    }

    fun observeActiveServices(uid: String): Flow<List<ServiceListing>> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "services"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::listing)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeMyServices(uid: String): Flow<List<ServiceListing>> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "services"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::listing)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeService(serviceId: String, uid: String): Flow<ServiceListing?> = flow {
        require(serviceId.isNotBlank() && uid.isNotBlank())
        val path = "services/$serviceId"
        emitAll(
            db.collection("services").document(serviceId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null else snap.read(MarketplaceDocument::listing)
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observeReviews(serviceId: String, uid: String): Flow<List<Review>> = flow {
        require(serviceId.isNotBlank() && uid.isNotBlank())
        val path = "services/$serviceId/reviews"
        emitAll(
            db.collection("services").document(serviceId).collection("reviews")
                .whereGreaterThanOrEqualTo("rating", 1)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::review)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeAllProfileReviews(uid: String): Flow<List<ProfileReview>> = flow {
        require(uid.isNotBlank())
        val path = "profileReviews"
        emitAll(
            db.collection(path)
                .whereGreaterThanOrEqualTo("rating", 1)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::profileReview)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null else snap.read(MarketplaceDocument::profile)
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observePublicProfile(targetUserId: String, currentUid: String): Flow<UserProfile?> = flow {
        require(targetUserId.isNotBlank() && currentUid.isNotBlank())
        val path = "publicProfiles/$targetUserId"
        emitAll(
            db.collection("publicProfiles").document(targetUserId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null else snap.read(MarketplaceDocument::profile)
                }
                .wrapFirestoreCatch(OperationType.GET, path, currentUid)
        )
    }

    fun observeFavoriteIds(uid: String): Flow<Set<String>> = flow {
        require(uid.isNotBlank())
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeOrders(uid: String): Flow<List<Order>> = flow {
        require(uid.isNotBlank())
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::order)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeThreads(uid: String): Flow<List<ChatThread>> = flow {
        require(uid.isNotBlank())
        val path = "threads"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::thread)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeThread(threadId: String, uid: String): Flow<ChatThread?> = flow {
        require(threadId.isNotBlank() && uid.isNotBlank())
        val path = "threads/$threadId"
        emitAll(
            db.collection("threads").document(threadId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null else snap.read(MarketplaceDocument::thread)
                }
                .wrapFirestoreCatch(OperationType.GET, path, uid)
        )
    }

    fun observeMessages(threadId: String, uid: String): Flow<List<ChatMessage>> = flow {
        require(threadId.isNotBlank() && uid.isNotBlank())
        val path = "threads/$threadId/messages"
        emitAll(
            db.collection("threads").document(threadId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::message)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    fun observeUserNotifications(uid: String): Flow<List<AppNotification>> = flow {
        require(uid.isNotBlank()) { "Blank UID" }
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.read(MarketplaceDocument::notification)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
    }

    private fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(40)
    }

    suspend fun registerFcmToken(token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.length < 10) return Result.success(Unit)
        val uidPreview = auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = tokenDocId(cleanToken)
        val path = "users/$uidPreview/fcmTokens/$docId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid)
                .collection("fcmTokens").document(docId)
                .set(
                    mapOf(
                        "token" to cleanToken.take(512),
                        "platform" to "android",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unregisterFcmToken(token: String): Result<Unit> {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = tokenDocId(cleanToken)
        val path = "users/$uid/fcmTokens/$docId"
        return try {
            db.collection("users").document(uid)
                .collection("fcmTokens").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (notifId.isBlank()) return Result.success(Unit)
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/notifications"
        return try {
            val unreadDocs = db.collection("users").document(uid)
                .collection("notifications")
                .whereEqualTo("read", false)
                .get()
                .await()
            if (!unreadDocs.isEmpty) {
                val batch = db.batch()
                unreadDocs.documents.forEach { doc ->
                    batch.update(doc.reference, "read", true)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (notifId.isBlank()) return Result.success(Unit)
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notifId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendUserNotificationInternal(
        recipientUid: String,
        senderId: String,
        senderName: String,
        type: NotificationType,
        title: String,
        body: String,
        targetType: String,
        targetId: String = "",
        peerId: String = "",
        peerName: String = "",
        serviceId: String = "",
        serviceTitle: String = "",
        userId: String = ""
    ) {
        if (recipientUid.isBlank() || recipientUid == DeletedPerson.ID || senderId.isBlank()) return
        val cleanSender = senderName.trim().take(60).ifBlank { "Потребител" }
        val cleanTitle = title.trim().take(120).ifBlank { type.displayLabel }
        val cleanBody = body.trim().take(400).ifBlank { return }
        runCatching {
            val payload = mutableMapOf<String, Any>(
                "recipientUid" to recipientUid,
                "senderId" to senderId,
                "senderName" to cleanSender,
                "type" to type.name,
                "title" to cleanTitle,
                "body" to cleanBody,
                "read" to false,
                "targetType" to targetType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (targetId.isNotBlank()) payload["targetId"] = targetId.take(120)
            if (peerId.isNotBlank()) payload["peerId"] = peerId.take(120)
            if (peerName.isNotBlank()) payload["peerName"] = peerName.take(60)
            if (serviceId.isNotBlank()) payload["serviceId"] = serviceId.take(120)
            if (serviceTitle.isNotBlank()) payload["serviceTitle"] = serviceTitle.take(120)
            if (userId.isNotBlank()) payload["userId"] = userId.take(120)

            db.collection("users").document(recipientUid)
                .collection("notifications")
                .document()
                .set(payload)
                .await()
        }
    }

    private suspend fun syncPublicProfile(
        uid: String,
        mutableFields: Map<String, Any>,
        createDefaults: Map<String, Any>? = null
    ) {
        runCatching {
            val publicRef = db.collection("publicProfiles").document(uid)
            val snap = publicRef.get().await()
            if (!snap.exists()) {
                val payload = (createDefaults ?: mutableFields) + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                publicRef.set(payload).await()
            } else {
                publicRef.update(mutableFields).await()
            }
        }
    }

    /**
     * Whether the deletion of this account has begun, here or on another phone. Asked only when the
     * profile is missing, so for everybody else it costs nothing.
     */
    private suspend fun isBeingDeleted(uid: String): Boolean = try {
        db.collection("account_deletions").document(uid).get().await().exists()
    } catch (e: FirebaseFirestoreException) {
        // Security rules from before account deletion know no such note, so there cannot be one.
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else throw e
    }

    /** Fails with [AccountBeingDeletedException] when the person is leaving: their profile must not come back. */
    suspend fun ensureUserProfileExists(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists() && isBeingDeleted(uid)) return Result.failure(AccountBeingDeletedException())
            val safeName = (user.displayName?.trim()?.takeIf { it.length >= 2 }
                ?: user.email?.substringBefore('@')?.takeIf { it.length >= 2 }
                ?: "Потребител").take(60)
            if (!snap.exists()) {
                val baseFields = mapOf(
                    "displayName" to safeName,
                    "headline" to "",
                    "city" to "София",
                    "bio" to "",
                    "skills" to emptyList<String>(),
                    "hourlyRateBgn" to 0,
                    "phone" to "",
                    "role" to UserRole.BOTH.name,
                    "interestedCategories" to emptyList<String>(),
                    "customServices" to emptyList<String>(),
                    "portfolioDescription" to "",
                    "portfolioImages" to emptyList<String>(),
                    "onboardingCompleted" to false,
                    "photoUrl" to (user.photoUrl?.toString()?.take(500) ?: "")
                )
                val userCreatePayload = baseFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(userCreatePayload).await()
                syncPublicProfile(uid, baseFields + ("updatedAt" to FieldValue.serverTimestamp()), baseFields)
            } else {
                val existing = snap.read(MarketplaceDocument::profile)
                val existingFields = mapOf(
                    "displayName" to existing.displayName.take(60).let { if (it.length < 2) safeName else it },
                    "headline" to existing.headline.take(100),
                    "city" to existing.city.take(80).ifBlank { "София" },
                    "bio" to existing.bio.take(500),
                    "skills" to existing.skills.take(24),
                    "hourlyRateBgn" to existing.hourlyRateBgn.coerceIn(0, 5000),
                    "phone" to existing.phone.take(30),
                    "role" to UserRole.fromKey(existing.role).name,
                    "interestedCategories" to existing.interestedCategories.take(16),
                    "customServices" to existing.customServices.take(30),
                    "portfolioDescription" to existing.portfolioDescription.take(800),
                    "portfolioImages" to existing.portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4),
                    "onboardingCompleted" to existing.onboardingCompleted,
                    "photoUrl" to existing.photoUrl.take(500)
                )
                syncPublicProfile(uid, existingFields + ("updatedAt" to FieldValue.serverTimestamp()), existingFields)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        displayName: String,
        city: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        headline: String,
        bio: String,
        hourlyRateBgn: Int,
        portfolioDescription: String,
        portfolioImages: List<String>
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Името трябва да съдържа поне 2 символа." }
            val cleanCity = city.trim().take(80)
            require(cleanCity.isNotEmpty()) { "Изберете населено място." }

            val cleanCategories = interestedCategories.map { it.name }.distinct().take(16)
            val cleanCustom = customServices.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(30)
            val cleanImages = portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)

            val updateFields = mapOf(
                "displayName" to cleanName,
                "city" to cleanCity,
                "role" to role.name,
                "interestedCategories" to cleanCategories,
                "customServices" to cleanCustom,
                "headline" to headline.trim().take(100),
                "bio" to bio.trim().take(500),
                "skills" to cleanCustom,
                "hourlyRateBgn" to hourlyRateBgn.coerceIn(0, 5000),
                "portfolioDescription" to portfolioDescription.trim().take(800),
                "portfolioImages" to cleanImages,
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("users").document(uid)
            docRef.update(updateFields).await()
            syncPublicProfile(uid, updateFields)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        headline: String,
        city: String,
        bio: String,
        skills: List<String>,
        hourlyRateBgn: Int,
        phone: String,
        role: UserRole,
        interestedCategories: List<ServiceCategory>,
        customServices: List<String>,
        portfolioDescription: String,
        portfolioImages: List<String>
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.length >= 2) { "Името трябва да съдържа поне 2 символа." }
            val cleanCity = city.trim().take(80)
            require(cleanCity.isNotEmpty()) { "Изберете населено място." }
            val cleanPhone = phone.trim().take(30)
            val cleanSkills = skills.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(30)
            val cleanCustom = customServices.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(30)
            val cleanCategories = interestedCategories.map { it.name }.distinct().take(16)
            val cleanImages = portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)

            val updateFields = mapOf(
                "displayName" to cleanName,
                "headline" to headline.trim().take(100),
                "city" to cleanCity,
                "bio" to bio.trim().take(500),
                "skills" to cleanSkills,
                "hourlyRateBgn" to hourlyRateBgn.coerceIn(0, 5000),
                "phone" to cleanPhone,
                "role" to role.name,
                "interestedCategories" to cleanCategories,
                "customServices" to cleanCustom,
                "portfolioDescription" to portfolioDescription.trim().take(800),
                "portfolioImages" to cleanImages,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val docRef = db.collection("users").document(uid)
            docRef.update(updateFields).await()
            syncPublicProfile(uid, updateFields)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveService(
        existingId: String?,
        ownerName: String,
        ownerTitle: String,
        ownerCity: String,
        ownerCities: List<String> = emptyList(),
        ownerPhone: String,
        title: String,
        listingType: ListingType = ListingType.OFFER,
        category: ServiceCategory,
        subcategory: String = "",
        subcategories: List<String> = emptyList(),
        customCategory: String,
        pricingType: PricingType = PricingType.TOTAL,
        description: String,
        tags: List<String>,
        galleryImages: List<String>,
        basicTitle: String,
        basicDesc: String,
        basicPriceBgn: Int,
        basicDays: Int,
        standardTitle: String,
        standardDesc: String,
        standardPriceBgn: Int,
        standardDays: Int,
        premiumTitle: String,
        premiumDesc: String,
        premiumPriceBgn: Int,
        premiumDays: Int,
        listingStatus: ListingStatus = ListingStatus.ACTIVE,
        companyName: String = "",
        companyAddress: String = "",
        companyWebsite: String = "",
        workingHours: String = ""
    ): Result<String> {
        var docPath = "services/${existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().take(2000)
            require(cleanTitle.length >= 5) { "Заглавието трябва да съдържа поне 5 символа." }
            require(cleanDesc.length >= 10) { "Описанието трябва да съдържа поне 10 символа." }

            val cleanCompanyName = if (listingType == ListingType.COMPANY) companyName.trim().take(80) else ""
            val cleanCompanyAddress = if (listingType == ListingType.COMPANY) companyAddress.trim().take(160) else ""
            val cleanCompanyWebsite = if (listingType == ListingType.COMPANY) normalizeWebsiteUrl(companyWebsite) else ""
            val cleanWorkingHours = if (listingType == ListingType.COMPANY) workingHours.trim().take(120) else ""
            if (listingType == ListingType.COMPANY) {
                require(cleanCompanyName.length >= 2) { "Въведете името на фирмата (поне 2 символа)." }
                require(cleanCompanyAddress.length >= 5) { "Въведете адрес на фирмата (поне 5 символа)." }
                require(isValidWebsiteUrl(cleanCompanyWebsite)) {
                    "Въведете валиден уебсайт (например https://firma.bg)."
                }
            }

            val cleanOwnerPhone = ownerPhone.trim().take(30)
            require(cleanOwnerPhone.count { it.isDigit() } >= 9) {
                "Въведете валиден телефонен номер за връзка (поне 9 цифри)."
            }

            val cleanSubcategories = subcategories
                .map { it.trim().take(120) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(25)
                .ifEmpty {
                    listOfNotNull(subcategory.trim().take(120).takeIf { it.isNotEmpty() })
                }
            val primarySubcategory = cleanSubcategories.firstOrNull().orEmpty()
            val cleanCustomCat = customCategory.trim().take(60)
            if (category == ServiceCategory.OTHER && cleanSubcategories.isEmpty()) {
                require(cleanCustomCat.length >= 2) { "Въведете име за персонализираната услуга или изберете подкатегория." }
            } else {
                require(cleanSubcategories.isNotEmpty()) { "Изберете поне една подкатегория от избраната категория." }
            }

            val resolvedStatus = if (existingId.isNullOrBlank()) ListingStatus.ACTIVE else listingStatus
            val isActive = resolvedStatus == ListingStatus.ACTIVE
            val cleanTags = tags.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(10)
            val cleanImages = galleryImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)
            val cleanOwnerName = ownerName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanCities = ownerCities.map { it.trim().take(80) }.filter { it.isNotEmpty() }.distinct().take(20)
                .ifEmpty { listOf(ownerCity.trim().take(80).ifEmpty { "София" }) }
            val cleanCity = formatOwnerCitySummary(cleanCities, fallback = ownerCity.trim().take(80).ifEmpty { "София" }).take(160)
            val allowNegotiable = listingType == ListingType.COMPANY && basicPriceBgn <= 0
            val savedBasicPrice = if (allowNegotiable) 0 else basicPriceBgn.coerceIn(1, 100000)
            val savedStandardPrice = if (allowNegotiable) 0 else standardPriceBgn.coerceIn(1, 100000)
            val savedPremiumPrice = if (allowNegotiable) 0 else premiumPriceBgn.coerceIn(1, 100000)

            val mutableFields = mapOf(
                "ownerName" to cleanOwnerName,
                "ownerTitle" to ownerTitle.trim().take(100),
                "ownerCity" to cleanCity,
                "ownerCities" to cleanCities,
                "ownerPhone" to cleanOwnerPhone,
                "companyName" to cleanCompanyName,
                "companyAddress" to cleanCompanyAddress,
                "companyWebsite" to cleanCompanyWebsite,
                "workingHours" to cleanWorkingHours,
                "title" to cleanTitle,
                "listingType" to listingType.name,
                "category" to category.name,
                "subcategory" to primarySubcategory,
                "subcategories" to cleanSubcategories,
                "customCategory" to cleanCustomCat,
                "pricingType" to pricingType.name,
                "description" to cleanDesc,
                "tags" to cleanTags,
                "galleryImages" to cleanImages,
                "basicTitle" to basicTitle.trim().take(60).ifEmpty { "Базов" },
                "basicDesc" to basicDesc.trim().take(300).ifEmpty { "Основен вариант" },
                "basicPriceBgn" to savedBasicPrice,
                "basicDays" to basicDays.coerceIn(0, 365),
                "standardTitle" to standardTitle.trim().take(60).ifEmpty { "Стандартен" },
                "standardDesc" to standardDesc.trim().take(300).ifEmpty { "Стандартен вариант" },
                "standardPriceBgn" to savedStandardPrice,
                "standardDays" to standardDays.coerceIn(0, 365),
                "premiumTitle" to premiumTitle.trim().take(60).ifEmpty { "Разширен" },
                "premiumDesc" to premiumDesc.trim().take(300).ifEmpty { "Пълен обхват на услугата" },
                "premiumPriceBgn" to savedPremiumPrice,
                "premiumDays" to premiumDays.coerceIn(0, 365),
                "active" to isActive,
                "listingStatus" to resolvedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingId.isNullOrBlank()) {
                val docRef = db.collection("services").document()
                docPath = docRef.path
                val createPayload = mutableFields + mapOf(
                    "ownerId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("services").document(existingId)
                docPath = docRef.path
                docRef.update(mutableFields).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateServiceStatus(serviceId: String, nextStatus: ListingStatus): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank())
            db.collection("services").document(serviceId).update(
                mapOf(
                    "listingStatus" to nextStatus.name,
                    "active" to (nextStatus == ListingStatus.ACTIVE),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank())
            db.collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(serviceId: String, currentlyFavorite: Boolean): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "users/$uidPreview/favorites/$serviceId"
        return try {
            val uid = requireUserId()
            require(serviceId.isNotBlank())
            val docRef = db.collection("users").document(uid)
                .collection("favorites").document(serviceId)
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "serviceId" to serviceId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyFavorite) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        service: ServiceListing,
        tierName: String,
        priceBgn: Int,
        days: Int,
        requirements: String,
        buyerName: String
    ): Result<String> {
        var docPath = "orders/new"
        return try {
            val uid = requireUserId()
            require(service.id.isNotBlank())
            require(service.ownerId != uid) { "Не можете да поръчате собствената си услуга." }
            val cleanReq = requirements.trim().take(1000)
            require(cleanReq.length >= 2) { "Опишете накратко изискванията си." }
            val cleanBuyer = buyerName.trim().take(60).let { if (it.length < 2) "Клиент" else it }
            val cleanSeller = service.ownerName.trim().take(60).let { if (it.length < 2) "Изпълнител" else it }

            val orderRef = db.collection("orders").document()
            docPath = orderRef.path
            val participants = listOf(uid, service.ownerId)
            orderRef.set(
                mapOf(
                    "serviceId" to service.id,
                    "serviceTitle" to service.title.take(120),
                    "sellerId" to service.ownerId,
                    "sellerName" to cleanSeller,
                    "buyerId" to uid,
                    "buyerName" to cleanBuyer,
                    "participantUids" to participants,
                    "packageTier" to tierName,
                    "priceBgn" to priceBgn.coerceIn(1, 100000),
                    "deliveryDays" to days.coerceIn(1, 365),
                    "requirements" to cleanReq,
                    "status" to OrderStatus.PENDING.name,
                    "reviewed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val isRequestListing = ListingType.fromKey(service.listingType) == ListingType.REQUEST
            val unitLabel = service.resolvedPricingType().unitLabel
            val messagePrefix = if (isRequestListing) {
                "Нова оферта ($priceBgn $unitLabel, ${formatDaysFull(days)})"
            } else {
                "Нова поръчка ($tierName, $priceBgn $unitLabel)"
            }
            sendMessage(
                peerId = service.ownerId,
                peerName = cleanSeller,
                myName = cleanBuyer,
                serviceTitle = service.title,
                text = "$messagePrefix: $cleanReq"
            )

            sendUserNotificationInternal(
                recipientUid = service.ownerId,
                senderId = uid,
                senderName = cleanBuyer,
                type = NotificationType.ORDER_NEW,
                title = if (isRequestListing) "Нова оферта по заявката ви" else "Нова заявка за поръчка",
                body = "$cleanBuyer ($priceBgn $unitLabel): ${service.title}",
                targetType = "orders",
                targetId = orderRef.id,
                peerId = uid,
                peerName = cleanBuyer,
                serviceId = service.id,
                serviceTitle = service.title
            )

            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, nextStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank())
            val orderRef = db.collection("orders").document(orderId)
            val snap = runCatching { orderRef.get().await() }.getOrNull()
            orderRef.update(
                mapOf(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (snap != null && snap.exists()) {
                val order = snap.read(MarketplaceDocument::order)
                val recipientUid = if (uid == order.sellerId) order.buyerId else order.sellerId
                val actorName = if (uid == order.sellerId) order.sellerName else order.buyerName
                if (recipientUid.isNotBlank() && recipientUid != uid) {
                    sendUserNotificationInternal(
                        recipientUid = recipientUid,
                        senderId = uid,
                        senderName = actorName,
                        type = NotificationType.ORDER_STATUS,
                        title = "Статус на поръчка: ${nextStatus.displayName}",
                        body = "$actorName обнови поръчката за „${order.serviceTitle.ifBlank { "Услуга" }}“.",
                        targetType = "orders",
                        targetId = orderId,
                        peerId = uid,
                        peerName = actorName,
                        serviceId = order.serviceId,
                        serviceTitle = order.serviceTitle
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        orderId: String,
        serviceId: String,
        authorName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val reviewPath = "services/$serviceId/reviews"
        return try {
            val uid = requireUserId()
            require(serviceId.isNotBlank() && orderId.isNotBlank())
            val cleanComment = comment.trim().take(600)
            require(cleanComment.length >= 2) { "Напишете кратък коментар." }
            val cleanAuthor = authorName.trim().take(60).let { if (it.length < 2) "Клиент" else it }
            val cleanRating = rating.coerceIn(1, 5)

            val orderSnap = runCatching {
                db.collection("orders").document(orderId).get().await()
            }.getOrNull()

            val reviewRef = db.collection("services").document(serviceId)
                .collection("reviews").document()
            reviewRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to cleanAuthor,
                    "rating" to cleanRating,
                    "comment" to cleanComment,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("orders").document(orderId).update(
                mapOf(
                    "reviewed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val order = orderSnap?.read(MarketplaceDocument::order)
            val sellerId = order?.sellerId.orEmpty()
            val serviceTitle = order?.serviceTitle.orEmpty()
            if (sellerId.isNotBlank() && sellerId != uid && sellerId != DeletedPerson.ID) {
                // The rating of the person is an extra. The rules accept it only after both confirmed the work in
                // their chat, and an order can be finished without that. The review above is saved in any case, so
                // the client must not see an error here.
                try {
                    if (bothConfirmedWork(uid, sellerId)) {
                        upsertProfileReviewInternal(
                            targetUserId = sellerId,
                            authorId = uid,
                            authorName = cleanAuthor,
                            rating = cleanRating,
                            orderContext = serviceTitle,
                            comment = cleanComment
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, "profileReviews/${sellerId}_$uid")
                }
                sendUserNotificationInternal(
                    recipientUid = sellerId,
                    senderId = uid,
                    senderName = cleanAuthor,
                    type = NotificationType.REVIEW,
                    title = "Нова оценка: ${cleanRating}★",
                    body = "$cleanAuthor остави отзив за „${serviceTitle.ifBlank { "Услуга" }}“: $cleanComment",
                    targetType = "service",
                    targetId = serviceId,
                    serviceId = serviceId,
                    serviceTitle = serviceTitle,
                    userId = sellerId
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reviewPath)
            Result.failure(e)
        }
    }

    /** Whether both people confirmed in their chat that the work is done. Without a chat the answer is no. */
    private suspend fun bothConfirmedWork(uid: String, peerId: String): Boolean {
        val thread = db.collection("threads").document(buildThreadId(uid, peerId)).get().await()
        val confirmedBy = (thread.get("completionConfirmedBy") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()
        return uid in confirmedBy && peerId in confirmedBy
    }

    private suspend fun upsertProfileReviewInternal(
        targetUserId: String,
        authorId: String,
        authorName: String,
        rating: Int,
        orderContext: String,
        comment: String
    ) {
        val docId = "${targetUserId}_$authorId"
        val docRef = db.collection("profileReviews").document(docId)
        val cleanContext = orderContext.trim().take(120)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "targetUserId" to targetUserId,
                    "authorId" to authorId,
                    "authorName" to authorName,
                    "rating" to rating,
                    "orderContext" to cleanContext,
                    "comment" to comment,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "authorName" to authorName,
                    "rating" to rating,
                    "orderContext" to cleanContext,
                    "comment" to comment,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun submitProfileReview(
        targetUserId: String,
        authorName: String,
        rating: Int,
        orderContext: String,
        comment: String
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "profileReviews/${targetUserId}_$uidPreview"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank() && targetUserId != uid) {
                "Не можете да оценявате собствения си профил."
            }
            require(bothConfirmedWork(uid, targetUserId)) {
                "Отзив може да се оставя само след като услугата е завършена и потвърдена и от двете страни."
            }
            val cleanComment = comment.trim().take(600)
            require(cleanComment.length >= 2) {
                "Напишете кратко описание за поръчката или коректността (поне 2 символа)."
            }
            val cleanAuthor = authorName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanRating = rating.coerceIn(1, 5)

            upsertProfileReviewInternal(
                targetUserId = targetUserId,
                authorId = uid,
                authorName = cleanAuthor,
                rating = cleanRating,
                orderContext = orderContext,
                comment = cleanComment
            )
            sendUserNotificationInternal(
                recipientUid = targetUserId,
                senderId = uid,
                senderName = cleanAuthor,
                type = NotificationType.REVIEW,
                title = "Нова оценка в профила (${cleanRating}★)",
                body = "$cleanAuthor ви оцени: $cleanComment",
                targetType = "user",
                targetId = targetUserId,
                peerId = uid,
                peerName = cleanAuthor,
                userId = targetUserId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProfileReview(targetUserId: String): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "profileReviews/${targetUserId}_$uidPreview"
        return try {
            val uid = requireUserId()
            require(targetUserId.isNotBlank())
            db.collection("profileReviews").document("${targetUserId}_$uid").delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun buildThreadId(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    suspend fun sendMessage(
        peerId: String,
        peerName: String,
        myName: String,
        serviceTitle: String,
        text: String
    ): Result<String> {
        var docPath = "threads"
        return try {
            val uid = requireUserId()
            require(peerId.isNotBlank() && peerId != uid) { "Невалиден получател." }
            require(peerId != DeletedPerson.ID) { DeletedPerson.MESSAGE }
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Съобщението не може да е празно." }
            val cleanMyName = myName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanPeerName = peerName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanTitle = serviceTitle.trim().take(120).ifEmpty { "Запитване за услуга" }

            val threadId = buildThreadId(uid, peerId)
            val threadRef = db.collection("threads").document(threadId)
            docPath = threadRef.path
            val participants = listOf(uid, peerId).sorted()
            val namesMap = mapOf(uid to cleanMyName, peerId to cleanPeerName)

            val snap = threadRef.get().await()
            if (!snap.exists()) {
                threadRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to namesMap,
                        "serviceTitle" to cleanTitle,
                        "lastMessage" to cleanText,
                        "lastSenderId" to uid,
                        "readByUids" to listOf(uid),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                threadRef.update(
                    mapOf(
                        "participantNames" to namesMap,
                        "serviceTitle" to cleanTitle,
                        "lastMessage" to cleanText,
                        "lastSenderId" to uid,
                        "readByUids" to listOf(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msgRef = threadRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to cleanMyName,
                    "participantUids" to participants,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendUserNotificationInternal(
                recipientUid = peerId,
                senderId = uid,
                senderName = cleanMyName,
                type = NotificationType.MESSAGE,
                title = "Отговор от $cleanMyName",
                body = cleanText,
                targetType = "chat",
                targetId = threadId,
                peerId = uid,
                peerName = cleanMyName,
                serviceTitle = cleanTitle
            )

            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markThreadAsRead(threadId: String): Result<Unit> {
        val docPath = "threads/$threadId"
        return try {
            val uid = requireUserId()
            require(threadId.isNotBlank())
            val threadRef = db.collection("threads").document(threadId)
            val snap = threadRef.get().await()
            if (snap.exists()) {
                threadRef.update("readByUids", FieldValue.arrayUnion(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markServiceCompletedByMe(
        peerId: String,
        peerName: String,
        myName: String,
        serviceTitle: String
    ): Result<String> {
        var docPath = "threads"
        return try {
            val uid = requireUserId()
            require(peerId.isNotBlank() && peerId != uid) { "Невалиден участник." }
            val cleanMyName = myName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanPeerName = peerName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanTitle = serviceTitle.trim().take(120).ifEmpty { "Изпълнена услуга" }
            val statusMessage = "✅ $cleanMyName отбеляза: Свърших услугата"

            val threadId = buildThreadId(uid, peerId)
            val threadRef = db.collection("threads").document(threadId)
            docPath = threadRef.path
            val participants = listOf(uid, peerId).sorted()
            val namesMap = mapOf(uid to cleanMyName, peerId to cleanPeerName)

            val snap = threadRef.get().await()
            if (!snap.exists()) {
                threadRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to namesMap,
                        "serviceTitle" to cleanTitle,
                        "lastMessage" to statusMessage,
                        "lastSenderId" to uid,
                        "readByUids" to listOf(uid),
                        "completionRequestedBy" to uid,
                        "completionConfirmedBy" to listOf(uid),
                        "completionRatedByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                threadRef.update(
                    mapOf(
                        "participantNames" to namesMap,
                        "serviceTitle" to cleanTitle,
                        "lastMessage" to statusMessage,
                        "lastSenderId" to uid,
                        "readByUids" to listOf(uid),
                        "completionRequestedBy" to uid,
                        "completionConfirmedBy" to listOf(uid),
                        "completionRatedByUids" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            threadRef.collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to cleanMyName,
                    "participantUids" to participants,
                    "text" to statusMessage,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendUserNotificationInternal(
                recipientUid = peerId,
                senderId = uid,
                senderName = cleanMyName,
                type = NotificationType.ORDER_STATUS,
                title = "Заявено завършване на услуга",
                body = "$cleanMyName отбеляза „Свърших услугата“ за $cleanTitle. Потвърдете в чата.",
                targetType = "chat",
                targetId = threadId,
                peerId = uid,
                peerName = cleanMyName,
                serviceTitle = cleanTitle
            )

            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmServiceCompletion(
        peerId: String,
        peerName: String,
        myName: String,
        serviceTitle: String
    ): Result<String> {
        var docPath = "threads"
        return try {
            val uid = requireUserId()
            require(peerId.isNotBlank() && peerId != uid) { "Невалиден участник." }
            val cleanMyName = myName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanPeerName = peerName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanTitle = serviceTitle.trim().take(120).ifEmpty { "Изпълнена услуга" }
            val statusMessage = "✅ $cleanMyName потвърди изпълнението на услугата"

            val threadId = buildThreadId(uid, peerId)
            val threadRef = db.collection("threads").document(threadId)
            docPath = threadRef.path
            val participants = listOf(uid, peerId).sorted()
            val namesMap = mapOf(uid to cleanMyName, peerId to cleanPeerName)

            val snap = threadRef.get().await()
            require(snap.exists()) { "Няма заявено изпълнение на услуга за потвърждаване." }

            threadRef.update(
                mapOf(
                    "participantNames" to namesMap,
                    "serviceTitle" to cleanTitle,
                    "lastMessage" to statusMessage,
                    "lastSenderId" to uid,
                    "readByUids" to listOf(uid),
                    "completionConfirmedBy" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            threadRef.collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to cleanMyName,
                    "participantUids" to participants,
                    "text" to statusMessage,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendUserNotificationInternal(
                recipientUid = peerId,
                senderId = uid,
                senderName = cleanMyName,
                type = NotificationType.ORDER_STATUS,
                title = "Изпълнението е потвърдено",
                body = "$cleanMyName потвърди завършването за $cleanTitle. Вече можете да оставите оценка.",
                targetType = "chat",
                targetId = threadId,
                peerId = uid,
                peerName = cleanMyName,
                serviceTitle = cleanTitle
            )

            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markCompletionPromptHandled(threadId: String): Result<Unit> {
        val docPath = "threads/$threadId"
        return try {
            val uid = requireUserId()
            require(threadId.isNotBlank())
            val threadRef = db.collection("threads").document(threadId)
            val snap = threadRef.get().await()
            if (snap.exists()) {
                threadRef.update("completionRatedByUids", FieldValue.arrayUnion(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}

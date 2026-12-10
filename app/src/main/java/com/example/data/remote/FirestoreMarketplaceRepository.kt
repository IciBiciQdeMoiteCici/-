package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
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

class PromoCodeException(message: String) : IllegalStateException(message)

data class PromoRedemptionResult(
    val durationDays: Long,
    val expiresAtMillis: Long
)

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
                    snapshot.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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
                    snapshot.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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
                    if (!snap.exists()) null
                    else snap.toObject(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                    snapshot.toObjects(
                        Review::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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
                    snapshot.toObjects(
                        ProfileReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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
                    if (!snap.exists()) null
                    else snap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                    if (!snap.exists()) null
                    else snap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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
                    snapshot.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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
                    if (!snap.exists()) null
                    else snap.toObject(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreCatch(OperationType.LIST, path, uid)
        )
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

    suspend fun ensureUserProfileExists(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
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
                    "phoneConfirmed" to false,
                    "role" to UserRole.BOTH.name,
                    "interestedCategories" to emptyList<String>(),
                    "customServices" to emptyList<String>(),
                    "portfolioDescription" to "",
                    "portfolioImages" to emptyList<String>(),
                    "onboardingCompleted" to false,
                    "photoUrl" to (user.photoUrl?.toString()?.take(500) ?: ""),
                    "subscriptionActive" to false,
                    "subscriptionTrialUntil" to 0L,
                    "subscriptionStatus" to "inactive",
                    "subscriptionExpiresAt" to 0L
                )
                val userCreatePayload = baseFields + mapOf(
                    "userId" to uid,
                    "usedPromoCode" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(userCreatePayload).await()
                syncPublicProfile(uid, baseFields + ("updatedAt" to FieldValue.serverTimestamp()), baseFields)
            } else {
                val existing = snap.toObject(UserProfile::class.java)
                if (existing != null) {
                    val expired = existing.isSubscriptionExpired()
                    val effectiveActive = if (expired) false else existing.hasActiveSubscription()
                    val effectiveStatus = if (effectiveActive) "active" else "inactive"
                    val effectiveExpiresAt = existing.effectiveSubscriptionExpiresAt()
                    if (expired) {
                        runCatching {
                            docRef.update(
                                mapOf(
                                    "subscriptionStatus" to "inactive",
                                    "subscriptionActive" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    val existingFields = mapOf(
                        "displayName" to existing.displayName.take(60).let { if (it.length < 2) safeName else it },
                        "headline" to existing.headline.take(100),
                        "city" to existing.city.take(40).ifBlank { "София" },
                        "bio" to existing.bio.take(500),
                        "skills" to existing.skills.take(12),
                        "hourlyRateBgn" to existing.hourlyRateBgn.coerceIn(0, 5000),
                        "phone" to existing.phone.take(30),
                        "phoneConfirmed" to existing.phoneConfirmed,
                        "role" to UserRole.fromKey(existing.role).name,
                        "interestedCategories" to existing.interestedCategories.take(12),
                        "customServices" to existing.customServices.take(12),
                        "portfolioDescription" to existing.portfolioDescription.take(800),
                        "portfolioImages" to existing.portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4),
                        "onboardingCompleted" to existing.onboardingCompleted,
                        "photoUrl" to existing.photoUrl.take(500),
                        "subscriptionActive" to effectiveActive,
                        "subscriptionTrialUntil" to existing.subscriptionTrialUntil.coerceAtLeast(0L),
                        "subscriptionStatus" to effectiveStatus,
                        "subscriptionExpiresAt" to effectiveExpiresAt.coerceAtLeast(0L)
                    )
                    syncPublicProfile(uid, existingFields + ("updatedAt" to FieldValue.serverTimestamp()), existingFields)
                }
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
        phone: String,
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
            require(cleanName.length >= 2) { "Името трябва да е поне 2 символа." }
            val cleanCity = city.trim().take(40)
            require(cleanCity.isNotEmpty()) { "Изберете град." }
            val cleanPhone = phone.trim().take(30)
            val phoneDigits = cleanPhone.count { it.isDigit() }
            require(phoneDigits >= 9) { "Въведете валиден телефонен номер (поне 9 цифри)." }

            val cleanCategories = interestedCategories.map { it.name }.distinct().take(12)
            val cleanCustom = customServices.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(12)
            val cleanImages = portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)

            val updateFields = mapOf(
                "displayName" to cleanName,
                "city" to cleanCity,
                "phone" to cleanPhone,
                "phoneConfirmed" to true,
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

    suspend fun updateSubscriptionStatus(
        active: Boolean,
        validUntilMillis: Long = 0L
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview"
        return try {
            val uid = requireUserId()
            val resolvedUntil = if (active) {
                if (validUntilMillis > System.currentTimeMillis()) validUntilMillis
                else System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000L
            } else {
                0L
            }

            val updateFields = mapOf(
                "subscriptionActive" to active,
                "subscriptionTrialUntil" to resolvedUntil,
                "subscriptionStatus" to if (active) "active" else "inactive",
                "subscriptionExpiresAt" to resolvedUntil,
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

    suspend fun deactivateExpiredSubscription(): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview"
        return try {
            val uid = requireUserId()
            val updateFields = mapOf(
                "subscriptionActive" to false,
                "subscriptionStatus" to "inactive",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updateFields).await()
            syncPublicProfile(uid, updateFields)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCode(rawCode: String): Result<PromoRedemptionResult> {
        val code = rawCode.trim().uppercase().filterNot(Char::isWhitespace)
        if (code.isEmpty()) {
            return Result.failure(PromoCodeException("Въведете промокод."))
        }
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "promo_codes/$code"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val promoRef = db.collection("promo_codes").document(code)

            val result = db.runTransaction { transaction ->
                val userSnap = transaction.get(userRef)
                val promoSnap = transaction.get(promoRef)

                val existingPromo = userSnap.getString("usedPromoCode")?.trim().orEmpty()
                if (existingPromo.isNotEmpty()) {
                    throw PromoCodeException("Вече сте използвали промокод за този акаунт.")
                }

                val isActive = promoSnap.getBoolean("active") == true
                val usedCount = (promoSnap.get("usedCount") as? Number)?.toLong() ?: -1L
                val maxUses = (promoSnap.get("maxUses") as? Number)?.toLong() ?: 0L
                val durationDays = (promoSnap.get("durationDays") as? Number)?.toLong() ?: 0L

                if (!promoSnap.exists() || !isActive || usedCount < 0L || maxUses <= 0L || usedCount >= maxUses || durationDays <= 0L) {
                    throw PromoCodeException("Невалиден или изчерпан промокод.")
                }

                val expiresAtMillis = System.currentTimeMillis() + durationDays * 24L * 60L * 60L * 1000L

                transaction.update(
                    userRef,
                    mapOf(
                        "subscriptionStatus" to "active",
                        "subscriptionActive" to true,
                        "subscriptionExpiresAt" to expiresAtMillis,
                        "subscriptionTrialUntil" to expiresAtMillis,
                        "usedPromoCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    promoRef,
                    mapOf("usedCount" to usedCount + 1L)
                )

                PromoRedemptionResult(durationDays = durationDays, expiresAtMillis = expiresAtMillis)
            }.await()

            syncPublicProfile(
                uid = uid,
                mutableFields = mapOf(
                    "subscriptionStatus" to "active",
                    "subscriptionActive" to true,
                    "subscriptionExpiresAt" to result.expiresAtMillis,
                    "subscriptionTrialUntil" to result.expiresAtMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val promoError = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<PromoCodeException>()
                .firstOrNull()
            if (promoError != null) {
                Result.failure(promoError)
            } else {
                handleFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            }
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
            require(cleanName.length >= 2) { "Името трябва да е поне 2 символа." }
            val cleanCity = city.trim().take(40)
            require(cleanCity.isNotEmpty()) { "Изберете град." }
            val cleanPhone = phone.trim().take(30)
            val cleanSkills = skills.map { it.trim().take(60) }.filter { it.isNotEmpty() }.take(12)
            val cleanCustom = customServices.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct().take(12)
            val cleanCategories = interestedCategories.map { it.name }.distinct().take(12)
            val cleanImages = portfolioImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)

            val updateFields = mapOf(
                "displayName" to cleanName,
                "headline" to headline.trim().take(100),
                "city" to cleanCity,
                "bio" to bio.trim().take(500),
                "skills" to cleanSkills,
                "hourlyRateBgn" to hourlyRateBgn.coerceIn(0, 5000),
                "phone" to cleanPhone,
                "phoneConfirmed" to (cleanPhone.count { it.isDigit() } >= 9),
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
        customCategory: String,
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
        premiumDays: Int
    ): Result<String> {
        var docPath = "services/${existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().take(2000)
            require(cleanTitle.length >= 5) { "Заглавието трябва да е поне 5 символа." }
            require(cleanDesc.length >= 10) { "Описанието трябва да е поне 10 символа." }

            val cleanCustomCat = customCategory.trim().take(60)
            if (category == ServiceCategory.OTHER) {
                require(cleanCustomCat.length >= 2) { "Въведете име за персонализираната категория." }
            }

            val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val cleanImages = galleryImages.filter { it.isNotBlank() && it.length <= 200_000 }.take(4)
            val cleanOwnerName = ownerName.trim().take(60).let { if (it.length < 2) "Потребител" else it }
            val cleanCities = ownerCities.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(20)
                .ifEmpty { listOf(ownerCity.trim().take(40).ifEmpty { "София" }) }
            val cleanCity = formatOwnerCitySummary(cleanCities, fallback = ownerCity.trim().take(40).ifEmpty { "София" })
            val cleanOwnerPhone = ownerPhone.trim().take(30)

            val mutableFields = mapOf(
                "ownerName" to cleanOwnerName,
                "ownerTitle" to ownerTitle.trim().take(100),
                "ownerCity" to cleanCity,
                "ownerCities" to cleanCities,
                "ownerPhone" to cleanOwnerPhone,
                "title" to cleanTitle,
                "listingType" to listingType.name,
                "category" to category.name,
                "customCategory" to cleanCustomCat,
                "description" to cleanDesc,
                "tags" to cleanTags,
                "galleryImages" to cleanImages,
                "basicTitle" to basicTitle.trim().take(60).ifEmpty { "Базов" },
                "basicDesc" to basicDesc.trim().take(300).ifEmpty { "Базов пакет" },
                "basicPriceBgn" to basicPriceBgn.coerceIn(1, 100000),
                "basicDays" to basicDays.coerceIn(0, 365),
                "standardTitle" to standardTitle.trim().take(60).ifEmpty { "Стандартен" },
                "standardDesc" to standardDesc.trim().take(300).ifEmpty { "Стандартен пакет" },
                "standardPriceBgn" to standardPriceBgn.coerceIn(1, 100000),
                "standardDays" to standardDays.coerceIn(0, 365),
                "premiumTitle" to premiumTitle.trim().take(60).ifEmpty { "Премиум" },
                "premiumDesc" to premiumDesc.trim().take(300).ifEmpty { "Премиум пакет" },
                "premiumPriceBgn" to premiumPriceBgn.coerceIn(1, 100000),
                "premiumDays" to premiumDays.coerceIn(0, 365),
                "active" to true,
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
            val messagePrefix = if (isRequestListing) {
                "Нова оферта ($priceBgn € · ${days} дн.)"
            } else {
                "Нова поръчка ($tierName · $priceBgn €)"
            }
            sendMessage(
                peerId = service.ownerId,
                peerName = cleanSeller,
                myName = cleanBuyer,
                serviceTitle = service.title,
                text = "$messagePrefix: $cleanReq"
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
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to nextStatus.name,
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

            val sellerId = orderSnap?.getString("sellerId").orEmpty()
            val serviceTitle = orderSnap?.getString("serviceTitle").orEmpty()
            if (sellerId.isNotBlank() && sellerId != uid) {
                upsertProfileReviewInternal(
                    targetUserId = sellerId,
                    authorId = uid,
                    authorName = cleanAuthor,
                    rating = cleanRating,
                    orderContext = serviceTitle,
                    comment = cleanComment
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
            val threadId = buildThreadId(uid, targetUserId)
            val threadSnap = db.collection("threads").document(threadId).get().await()
            val confirmedBy = (threadSnap.get("completionConfirmedBy") as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
            require(threadSnap.exists() && uid in confirmedBy && targetUserId in confirmedBy) {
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

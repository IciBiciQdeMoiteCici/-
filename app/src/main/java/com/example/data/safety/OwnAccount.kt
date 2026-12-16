package com.example.data.safety

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.example.R
import com.example.data.local.UserPreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** What became of the sign-in record after the app asked Firebase to delete it. */
sealed interface SignInRemoval {
    data object Deleted : SignInRemoval

    /** Firebase deletes a sign-in only a few minutes after the person has confirmed who they are. */
    data object NeedsConfirmation : SignInRemoval

    data class Failed(val message: String) : SignInRemoval
}

/** The signed-in account itself and what the app keeps about it on this phone. */
interface OwnAccount {

    /** Null when nobody is signed in any more. */
    val userId: String?

    suspend fun deleteSignIn(): SignInRemoval

    /** Clears settings, saved copies, shown notifications and the address for notifications of this phone. */
    suspend fun clearPhone()
}

/** "Already gone" counts only when Firebase says that the account does not exist. */
internal fun removalAfter(error: Exception): SignInRemoval = when {
    error is FirebaseAuthRecentLoginRequiredException -> SignInRemoval.NeedsConfirmation
    error is FirebaseAuthException -> when (error.errorCode) {
        "ERROR_USER_NOT_FOUND" -> SignInRemoval.Deleted
        "ERROR_USER_TOKEN_EXPIRED", "ERROR_REQUIRES_RECENT_LOGIN" -> SignInRemoval.NeedsConfirmation
        "ERROR_USER_DISABLED" -> SignInRemoval.Failed(
            "Този акаунт е спрян и самият вход не може да бъде изтрит оттук. Поискайте го от екипа на УслугиБГ."
        )
        else -> SignInRemoval.Failed(SIGN_IN_LEFT)
    }
    generateSequence<Throwable>(error) { it.cause }.take(8).any { it is FirebaseNetworkException } ->
        SignInRemoval.Failed("Няма интернет връзка. Проверете мрежата и опитайте отново.")
    else -> SignInRemoval.Failed(SIGN_IN_LEFT)
}

/** Deletes the phone's copy of the database. The next `getInstance` opens a new connection with an empty one. */
internal suspend fun closeAndForget(db: FirebaseFirestore) {
    db.terminate().await()
    db.clearPersistence().await()
}

private const val SIGN_IN_LEFT = "Данните ви са изтрити, но самият вход още не е. Опитайте отново."

class FirebaseOwnAccount(context: Context) : OwnAccount {

    private val app = context.applicationContext

    override val userId: String? get() = Firebase.auth.currentUser?.uid

    override suspend fun deleteSignIn(): SignInRemoval {
        val user = Firebase.auth.currentUser ?: return SignInRemoval.NeedsConfirmation
        val result = try {
            user.delete().await()
            SignInRemoval.Deleted
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "deleteSignIn: ${(error as? FirebaseAuthException)?.errorCode ?: error::class.java.simpleName}")
            removalAfter(error)
        }
        // Also when another phone was faster: nobody may stay signed in with an account that is gone.
        if (result == SignInRemoval.Deleted) Firebase.auth.signOut()
        return result
    }

    /** One step that fails must not keep the others, or the account, from being deleted. */
    @OptIn(ExperimentalCoilApi::class)
    override suspend fun clearPhone() {
        step("notifications") { FirebaseMessaging.getInstance().deleteToken().await() }
        step("settings") { UserPreferencesRepository(app).clear() }
        // Otherwise Google could sign the person in by itself at the next start and make a new account.
        step("google") { CredentialManager.create(app).clearCredentialState(ClearCredentialStateRequest()) }
        step("database") { closeAndForget(FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))) }
        step("pictures") {
            app.imageLoader.memoryCache?.clear()
            app.imageLoader.diskCache?.clear()
        }
        step("shown notifications") { NotificationManagerCompat.from(app).cancelAll() }
    }

    private suspend fun step(name: String, block: suspend () -> Unit) {
        try {
            withTimeout(STEP_LIMIT_MS) { block() }
        } catch (error: TimeoutCancellationException) {
            Log.w(TAG, "clearPhone: $name took too long")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "clearPhone: $name failed (${error::class.java.simpleName})")
        }
    }

    private companion object {
        const val TAG = "AccountDeletion"
        const val STEP_LIMIT_MS = 8_000L
    }
}

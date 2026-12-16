package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.widget.Toast
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** What came of asking a signed-in person to confirm with Google that it is really them. */
sealed interface IdentityCheck {
    data object Confirmed : IdentityCheck

    /** The window was closed before anything was confirmed. */
    data object Cancelled : IdentityCheck

    data class Failed(val message: String) : IdentityCheck
}

internal fun identityProblem(error: Exception): String = when {
    error is FirebaseAuthException && error.errorCode == "ERROR_USER_MISMATCH" ->
        "Избрахте друг Google акаунт. Изберете този, с който влизате в УслугиБГ."
    generateSequence<Throwable>(error) { it.cause }.take(8).any { it is FirebaseNetworkException } ->
        "Няма интернет връзка. Проверете мрежата и опитайте отново."
    error is NoCredentialException ->
        "На телефона няма Google акаунт. Добавете този, с който влизате в УслугиБГ, и опитайте отново."
    else -> "Google не потвърди, че сте вие. Опитайте отново."
}

object GoogleAuthManager {

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val existing = Firebase.auth.currentUser
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }
        val activity = context.findActivity() ?: run {
            Log.w(TAG, "Auto sign-in skipped: no Activity context found")
            onUnauthenticated()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (e: Exception) {
            Log.e(TAG, "Auto sign-in aborted: missing R.string.default_web_client_id", e)
            onUnauthenticated()
            return
        }
        if (clientId.isBlank()) {
            Log.e(TAG, "Auto sign-in aborted: R.string.default_web_client_id is blank")
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val user = result.user
                    if (user != null) {
                        onAuthSuccess(user)
                    } else {
                        Log.w(TAG, "Auto sign-in returned null FirebaseUser")
                        onUnauthenticated()
                    }
                } else {
                    Log.w(TAG, "Auto sign-in returned unexpected credential type: ${cred.type}")
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialException) {
                Log.w(TAG, "Auto sign-in skipped (type=${e.type}): ${e.errorMessage ?: e.message}", e)
                onUnauthenticated()
            } catch (e: Exception) {
                Log.e(TAG, "Auto sign-in failed (${e::class.java.simpleName}): ${e.message}", e)
                onUnauthenticated()
            }
        }
    }

    private fun showShortToast(context: Context, message: String) {
        val appContext = context.applicationContext ?: context
        Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
    }

    fun signInWithGoogle(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit
    ) {
        val activity = context.findActivity()
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In configuration missing: R.string.default_web_client_id not found", e)
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Липсва конфигурация за вход с Google (default_web_client_id)."
            showShortToast(context, msg)
            onAuthError(msg)
            return
        }
        if (clientId.isBlank()) {
            Log.e(TAG, "Google Sign-In configuration invalid: R.string.default_web_client_id is blank")
            val msg = "Празен default_web_client_id в google-services.json."
            showShortToast(context, msg)
            onAuthError(msg)
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = if (activity != null) {
                    credentialManager.getCredential(activity, request).credential
                } else {
                    credentialManager.getCredential(context, request).credential
                }
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val result = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val user = result.user
                    if (user != null) {
                        onAuthSuccess(user)
                    } else {
                        Log.e(TAG, "Firebase.auth.signInWithCredential returned null user")
                        val msg = "Неуспешен вход с Google профил."
                        withContext(Dispatchers.Main.immediate) { showShortToast(context, msg) }
                        onAuthError(msg)
                    }
                } else {
                    Log.e(TAG, "Unexpected credential type: ${cred.type}")
                    val msg = "Неочакван тип идентификационни данни."
                    withContext(Dispatchers.Main.immediate) { showShortToast(context, msg) }
                    onAuthError(msg)
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(
                    TAG,
                    "Google Sign-In cancelled (type=${e.type}): ${e.errorMessage ?: e.message}",
                    e
                )
                val msg = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "Входът с Google беше отказан."
                withContext(Dispatchers.Main.immediate) { showShortToast(context, msg) }
                onAuthCancelled()
            } catch (e: GetCredentialException) {
                Log.e(
                    TAG,
                    "Google Sign-In GetCredentialException (type=${e.type}): ${e.errorMessage ?: e.message}",
                    e
                )
                val msg = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "Грешка при вход с Google."
                withContext(Dispatchers.Main.immediate) { showShortToast(context, msg) }
                onAuthError(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed (${e::class.java.simpleName}): ${e.message}", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "Грешка при вход с Google."
                withContext(Dispatchers.Main.immediate) { showShortToast(context, msg) }
                onAuthError(msg)
            }
        }
    }

    /**
     * Asks the signed-in person to confirm with Google that it is them, before something that cannot be
     * undone. It signs nobody in or out: with another Google account it only fails.
     */
    suspend fun confirmIdentity(context: Context, credentialManager: CredentialManager): IdentityCheck {
        return try {
            val user = checkNotNull(Firebase.auth.currentUser) { "Nobody is signed in" }
            val option = GetSignInWithGoogleOption
                .Builder(serverClientId = context.getString(R.string.default_web_client_id).trim())
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = credentialManager.getCredential(context.findActivity() ?: context, request).credential
            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
            user.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
            IdentityCheck.Confirmed
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            IdentityCheck.Cancelled
        } catch (e: Exception) {
            Log.w(TAG, "Identity not confirmed (${e::class.java.simpleName})")
            IdentityCheck.Failed(identityProblem(e))
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state (${e::class.java.simpleName}): ${e.message}", e)
                } finally {
                    Firebase.auth.signOut()
                    withContext(Dispatchers.Main.immediate) {
                        onSignOutComplete()
                    }
                }
            }
        }
    }
}

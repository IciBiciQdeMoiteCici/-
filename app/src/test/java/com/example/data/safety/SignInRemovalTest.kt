package com.example.data.safety

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What Firebase answers when the sign-in is to be deleted, and what the app makes of it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SignInRemovalTest {

    private fun messageOf(error: Exception) = (removalAfter(error) as SignInRemoval.Failed).message

    @Test
    fun `an old sign-in has to be confirmed again`() {
        assertEquals(
            SignInRemoval.NeedsConfirmation,
            removalAfter(FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "old"))
        )
        assertEquals(
            SignInRemoval.NeedsConfirmation,
            removalAfter(FirebaseAuthInvalidUserException("ERROR_USER_TOKEN_EXPIRED", "expired"))
        )
    }

    @Test
    fun `only an account that is not there any more counts as deleted`() {
        assertEquals(SignInRemoval.Deleted, removalAfter(FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "gone")))
        assertTrue(messageOf(FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "stopped")).contains("акаунт е спрян"))
        assertTrue(messageOf(FirebaseAuthException("ERROR_OTHER", "?")).contains("самият вход още не е"))
        assertTrue(messageOf(IllegalStateException("?")).contains("самият вход още не е"))
    }

    @Test
    fun `without a connection it says so`() {
        assertTrue(messageOf(FirebaseNetworkException("offline")).startsWith("Няма интернет връзка."))
        assertTrue(messageOf(RuntimeException(FirebaseNetworkException("offline"))).startsWith("Няма интернет връзка."))
    }
}

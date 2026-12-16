package com.example.auth

import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The reasons why Google did not confirm the person, in their words. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IdentityCheckTest {

    @Test
    fun `another Google account is not accepted`() {
        val message = identityProblem(FirebaseAuthInvalidCredentialsException("ERROR_USER_MISMATCH", "other person"))
        assertTrue(message, message.startsWith("Избрахте друг Google акаунт."))
    }

    @Test
    fun `the person learns what to do`() {
        assertTrue(identityProblem(FirebaseNetworkException("offline")).startsWith("Няма интернет връзка."))
        assertTrue(identityProblem(NoCredentialException()).startsWith("На телефона няма Google акаунт."))
        val general = "Google не потвърди, че сте вие. Опитайте отново."
        assertEquals(general, identityProblem(GetCredentialUnknownException("[28444] Developer console is not set up correctly.")))
        assertEquals(general, identityProblem(FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "?")))
    }
}

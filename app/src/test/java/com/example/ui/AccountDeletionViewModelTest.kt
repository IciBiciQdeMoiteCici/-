package com.example.ui

import com.example.auth.IdentityCheck
import com.example.data.safety.AccountEraser
import com.example.data.safety.ErasureStep
import com.example.data.safety.OwnAccount
import com.example.data.safety.SafetyRefusedException
import com.example.data.safety.SignInRemoval
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ANNA = "anna"

/** The order of a deletion and everything that can interrupt it, with invented answers instead of Firebase. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AccountDeletionViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    /** What was called, in order. */
    private val done = mutableListOf<String>()

    private var signedIn: String? = ANNA
    private val removals = ArrayDeque<SignInRemoval>()
    private val failuresOfBegin = ArrayDeque<Exception>()
    private val failuresOfErase = ArrayDeque<Exception>()
    private var erasersMade = 0

    private val account = object : OwnAccount {
        override val userId get() = signedIn

        override suspend fun deleteSignIn(): SignInRemoval {
            done += "sign-in"
            return removals.removeFirstOrNull() ?: SignInRemoval.Deleted.also { signedIn = null }
        }

        override suspend fun clearPhone() {
            done += "phone"
        }
    }

    private inner class FakeEraser : AccountEraser {
        override suspend fun begin(userId: String) {
            done += "begin $userId"
            failuresOfBegin.removeFirstOrNull()?.let { throw it }
        }

        override suspend fun erase(userId: String, onStep: (ErasureStep) -> Unit) {
            done += "erase $userId"
            onStep(ErasureStep.LISTINGS)
            failuresOfErase.removeFirstOrNull()?.let { throw it }
            ErasureStep.entries.drop(1).forEach(onStep)
        }
    }

    private val model by lazy { AccountDeletionViewModel(account) { erasersMade++; FakeEraser() } }

    private fun offline() = FirebaseFirestoreException("UNAVAILABLE: no network", FirebaseFirestoreException.Code.UNAVAILABLE)
    private val confirmed: suspend () -> IdentityCheck = { IdentityCheck.Confirmed }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `first the note, then the data, then the phone and the sign-in last`() = runTest(dispatcher) {
        val seen = mutableListOf<AccountDeletionState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.state.collect { seen += it } }
        model.confirmAndDelete(ANNA, confirmed)
        advanceUntilIdle()

        assertEquals(listOf("begin $ANNA", "erase $ANNA", "phone", "sign-in"), done)
        assertEquals(AccountDeletionState.Done, model.state.value)
        assertNull(model.unfinished.value)
        assertEquals(AccountDeletionState.Idle(isBusy = true), seen[1])
        assertTrue(AccountDeletionState.Running(step = null) in seen)
    }

    @Test
    fun `nothing happens when Google's window is closed`() = runTest(dispatcher) {
        model.confirmAndDelete(ANNA) { IdentityCheck.Cancelled }
        advanceUntilIdle()
        val state = model.state.value as AccountDeletionState.Idle
        assertNull(state.problem)
        assertTrue(state.note!!.contains("Нищо не е изтрито"))
        assertTrue(done.isEmpty())
    }

    @Test
    fun `nothing happens with the wrong Google account`() = runTest(dispatcher) {
        model.confirmAndDelete(ANNA) { IdentityCheck.Failed("Избрахте друг Google акаунт.") }
        advanceUntilIdle()
        assertEquals("Избрахте друг Google акаунт. Нищо не е изтрито.", (model.state.value as AccountDeletionState.Idle).problem)
        assertTrue(done.isEmpty())
    }

    @Test
    fun `turning the phone while Google asks takes the question back`() = runTest(dispatcher) {
        val page = launch { model.confirmAndDelete(ANNA) { awaitCancellation() } }
        runCurrent()
        assertTrue((model.state.value as AccountDeletionState.Idle).isBusy)
        page.cancel()
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Idle(), model.state.value)
        assertTrue(done.isEmpty())
    }

    @Test
    fun `pressing twice asks once`() = runTest(dispatcher) {
        var asked = 0
        val answer = CompletableDeferred<IdentityCheck>()
        repeat(2) { launch { model.confirmAndDelete(ANNA) { asked++; answer.await() } } }
        runCurrent()
        answer.complete(IdentityCheck.Confirmed)
        advanceUntilIdle()
        assertEquals(1, asked)
        assertEquals(1, done.count { it.startsWith("begin") })
    }

    @Test
    fun `without a connection the deletion does not begin`() = runTest(dispatcher) {
        failuresOfBegin += offline()
        model.confirmAndDelete(ANNA, confirmed)
        advanceUntilIdle()
        val problem = (model.state.value as AccountDeletionState.Idle).problem!!
        assertTrue(problem, problem.startsWith("Изтриването не започна. Няма стабилна интернет връзка."))
        assertEquals(listOf("begin $ANNA"), done)
        assertNull(model.unfinished.value)

        model.forgetProblem()
        assertEquals(AccountDeletionState.Idle(), model.state.value)
    }

    @Test
    fun `a deletion that stops goes on where the person wants it`() = runTest(dispatcher) {
        failuresOfErase += offline()
        model.confirmAndDelete(ANNA, confirmed)
        advanceUntilIdle()
        assertTrue(model.state.value is AccountDeletionState.Interrupted)
        assertEquals(ANNA, model.unfinished.value)

        val before = erasersMade
        model.retry()
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Done, model.state.value)
        assertEquals("a new connection for each attempt", before + 1, erasersMade)
        assertEquals(1, done.count { it.startsWith("begin") })
    }

    @Test
    fun `the next start goes on without asking`() = runTest(dispatcher) {
        model.resume(ANNA)
        model.resume(ANNA)
        advanceUntilIdle()
        assertEquals(listOf("erase $ANNA", "phone", "sign-in"), done)
        assertEquals(AccountDeletionState.Done, model.state.value)
    }

    @Test
    fun `nobody else's deletion goes on`() = runTest(dispatcher) {
        signedIn = "boris"
        model.resume(ANNA)
        signedIn = null
        model.resume(ANNA)
        advanceUntilIdle()
        assertTrue(done.isEmpty())
        assertEquals(AccountDeletionState.Idle(), model.state.value)
    }

    @Test
    fun `an old confirmation is asked for again`() = runTest(dispatcher) {
        removals += SignInRemoval.NeedsConfirmation
        model.resume(ANNA)
        advanceUntilIdle()
        assertEquals(AccountDeletionState.ConfirmAgain(), model.state.value)

        model.confirmAgain { IdentityCheck.Cancelled }
        assertEquals(AccountDeletionState.ConfirmAgain(), model.state.value)
        model.confirmAgain { IdentityCheck.Failed("Избрахте друг Google акаунт.") }
        assertEquals(AccountDeletionState.ConfirmAgain(problem = "Избрахте друг Google акаунт."), model.state.value)
        val page = launch { model.confirmAgain { awaitCancellation() } }
        runCurrent()
        assertEquals(AccountDeletionState.ConfirmAgain(isBusy = true), model.state.value)
        page.cancel()
        advanceUntilIdle()
        assertEquals(AccountDeletionState.ConfirmAgain(), model.state.value)

        model.confirmAgain(confirmed)
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Done, model.state.value)
    }

    @Test
    fun `whoever leaves without confirming is not let into the app again`() = runTest(dispatcher) {
        removals += SignInRemoval.NeedsConfirmation
        model.resume(ANNA)
        advanceUntilIdle()
        signedIn = null
        model.leave()
        assertEquals(AccountDeletionState.Idle(), model.state.value)
        assertEquals(ANNA, model.unfinished.value)

        signedIn = ANNA
        model.resume(ANNA)
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Done, model.state.value)
        assertNull(model.unfinished.value)
    }

    @Test
    fun `if Firebase has signed the person out, the app says what is left to do`() = runTest(dispatcher) {
        failuresOfErase += offline()
        failuresOfErase += offline()
        model.resume(ANNA)
        advanceUntilIdle()
        assertTrue(model.state.value is AccountDeletionState.Interrupted)
        signedIn = null
        model.retry()
        advanceUntilIdle()
        val problem = (model.state.value as AccountDeletionState.Idle).problem!!
        // If another phone has finished, a new sign-in would only make a new account.
        assertTrue(problem, problem.contains("от друг телефон, всичко е готово"))
        assertTrue(problem, problem.contains("влезте още веднъж със същия Google акаунт"))
        assertEquals(ANNA, model.unfinished.value)
    }

    @Test
    fun `a sign-in that cannot be deleted is never called deleted`() = runTest(dispatcher) {
        removals += SignInRemoval.Failed("Няма интернет връзка.")
        model.resume(ANNA)
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Interrupted("Няма интернет връзка."), model.state.value)
        model.retry()
        advanceUntilIdle()
        assertEquals(AccountDeletionState.Done, model.state.value)
    }

    @Test
    fun `technical words of an error are not shown`() = runTest(dispatcher) {
        failuresOfErase += IllegalStateException("The client has already been terminated")
        model.resume(ANNA)
        advanceUntilIdle()
        val problem = (model.state.value as AccountDeletionState.Interrupted).problem
        assertFalse(problem, problem.contains("terminated"))

        failuresOfErase += SafetyRefusedException(
            FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        )
        model.retry()
        advanceUntilIdle()
        assertTrue((model.state.value as AccountDeletionState.Interrupted).problem.startsWith("Сървърът не прие заявката."))
    }

    @Test
    fun `after the last page the app starts from the beginning`() = runTest(dispatcher) {
        model.resume(ANNA)
        advanceUntilIdle()
        model.leave()
        assertEquals(AccountDeletionState.Idle(), model.state.value)
    }
}

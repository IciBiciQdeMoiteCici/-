package com.example.ui

import com.example.data.remote.ServiceListing
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What somebody sees of the people they have blocked, and what those people learn about it: nothing. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BlockedPeopleFilterTest {

    private val ofBoris = ServiceListing(id = "l1", ownerId = "boris")
    private val ofVera = ServiceListing(id = "l2", ownerId = "vera")

    private suspend fun shown(state: UiState<List<ServiceListing>>, blocked: Set<String>?) =
        flowOf(state).withoutBlocked(flowOf(blocked)) { it.ownerId }.first()

    @Test
    fun `the listings of blocked people are left out`() = runTest {
        val all = UiState.Success(listOf(ofBoris, ofVera))
        assertEquals(UiState.Success(listOf(ofVera)), shown(all, setOf("boris")))
        assertEquals(all, shown(all, emptySet()))
        assertEquals(all, shown(all, setOf("somebody else")))
    }

    @Test
    fun `nothing is shown before it is known who is blocked`() = runTest {
        assertEquals(UiState.Loading, shown(UiState.Success(listOf(ofBoris, ofVera)), null))
    }

    @Test
    fun `an error stays an error`() = runTest {
        val failed = UiState.Error("Няма интернет връзка")
        assertEquals(failed, shown(failed, null))
        assertEquals(failed, shown(failed, setOf("boris")))
    }

    @Test
    fun `a blocked person reads a text that does not give it away`() {
        val neutral = "Съобщението не може да бъде изпратено."
        val refused = FirebaseFirestoreException("PERMISSION_DENIED", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        assertEquals(neutral, sendingProblem(refused, neutral))
        assertEquals("also inside another exception", neutral, sendingProblem(IllegalStateException(refused), neutral))
        val offline = FirebaseFirestoreException("UNAVAILABLE", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertNotEquals("a lost connection is named as such", neutral, sendingProblem(offline, neutral))
    }
}

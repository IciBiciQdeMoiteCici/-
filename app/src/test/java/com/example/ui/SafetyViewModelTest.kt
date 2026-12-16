package com.example.ui

import androidx.lifecycle.viewModelScope
import com.example.data.remote.ServiceListing
import com.example.data.safety.BlockedPerson
import com.example.data.safety.ContentReport
import com.example.data.safety.DeletedPerson
import com.example.data.safety.FakeSafety
import com.example.data.safety.FakeTermsMemory
import com.example.data.safety.LegalLinks
import com.example.data.safety.ModerationAction
import com.example.data.safety.ReportReason
import com.example.data.safety.ReportStatus
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.data.safety.SafetyRefusedException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
private const val BORIS = "boris"
private const val HALF_A_MINUTE = 30_001L

/** Blocked people, reports, decisions and terms, with [FakeSafety] instead of the database. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SafetyViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val database = FakeSafety()
    private val phone = FakeTermsMemory()
    private val online = LegalLinks(privacy = "https://example.com/p", terms = "https://example.com/t", termsVersion = "v1")

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val models = mutableListOf<SafetyViewModel>()

    private fun model(user: String = ANNA, links: LegalLinks = LegalLinks()) =
        SafetyViewModel(database, user, phone, links).also { models += it }

    /** Without a connection a view model asks again for ever, so each one has to end with its test. */
    private fun check(body: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            models.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun offline() = FirebaseFirestoreException("UNAVAILABLE: no network", FirebaseFirestoreException.Code.UNAVAILABLE)

    /** Keeps a flow running the way a visible screen does. */
    private fun TestScope.watch(flow: Flow<*>) = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }

    private fun <T> data(state: DirectoryState<T>): T = (state as DirectoryState.Ready).data

    private val listing = ReportTarget(ReportType.LISTING, "l1", ownerId = BORIS, quote = "Ремонт на покриви")
    private val review = ReportTarget(ReportType.SERVICE_REVIEW, "r1", parentId = "l2", ownerId = BORIS, quote = "Лъжлив отзив")
    private fun report(target: ReportTarget = listing, status: ReportStatus = ReportStatus.PENDING) =
        ContentReport(target, ANNA, ReportReason.FRAUD, status = status)

    /* ── Blocked people ── */

    @Test
    fun `nobody is treated as not blocked before the list is known`() = check {
        database.blocked.value = mapOf(ANNA to listOf(BlockedPerson(BORIS)))
        val model = model()
        assertNull(model.blockedIds.value)
        runCurrent()
        assertEquals(setOf(BORIS), model.blockedIds.value)
    }

    @Test
    fun `blocking and unblocking is saved and said`() = check {
        val model = model()
        model.block(BORIS, "Борис")
        runCurrent()
        assertEquals(listOf(BORIS), database.blockedBy(ANNA))
        assertEquals(setOf(BORIS), model.blockedIds.value)
        assertEquals("Блокирахте Борис.", model.message.value)

        model.unblock(BORIS, "Борис")
        runCurrent()
        assertEquals(emptySet<String>(), model.blockedIds.value)
        assertEquals("Отблокирахте Борис.", model.message.value)
    }

    @Test
    fun `nobody blocks themselves or somebody who has left`() = check {
        val model = model()
        for (id in listOf(ANNA, DeletedPerson.ID, "")) model.block(id, "Някой")
        runCurrent()
        assertTrue(database.blockedBy(ANNA).isEmpty())
    }

    @Test
    fun `without a connection the app opens and asks again later`() = check {
        database.blocked.value = mapOf(ANNA to listOf(BlockedPerson(BORIS)))
        database.failure = offline()
        val model = model()
        runCurrent()
        assertTrue(model.blocked.value is DirectoryState.Failed)
        assertEquals("nothing is known, so nobody can be hidden", emptySet<String>(), model.blockedIds.value)

        database.failure = null
        advanceTimeBy(HALF_A_MINUTE)
        assertEquals(setOf(BORIS), model.blockedIds.value)
    }

    @Test
    fun `a lost connection does not unblock anybody`() = check {
        database.blocked.value = mapOf(ANNA to listOf(BlockedPerson(BORIS)))
        val model = model()
        runCurrent()
        database.failure = offline()
        database.blocked.value = emptyMap()
        runCurrent()
        assertTrue(model.blocked.value is DirectoryState.Failed)
        assertEquals(setOf(BORIS), model.blockedIds.value)
    }

    @Test
    fun `with the older security rules the rest of the app still works`() = check {
        database.failure = SafetyRefusedException()
        val model = model(links = online)
        runCurrent()
        assertEquals(DirectoryState.Unavailable, model.blocked.value)
        assertEquals(emptySet<String>(), model.blockedIds.value)
        assertEquals("nobody is kept out by terms that cannot be stored yet", TermsState.Open, model.terms.value)
        model.block(BORIS, "Борис")
        runCurrent()
        assertEquals("Сървърът не прие заявката. Опитайте отново след малко.", model.message.value)
    }

    @Test
    fun `somebody has left only when the server says so`() = check {
        val model = model()
        assertFalse(model.observeHasLeft(BORIS).first())
        database.gone.value = setOf(BORIS)
        assertTrue(model.observeHasLeft(BORIS).first())
        database.failure = offline()
        assertEquals(listOf(false), model.observeHasLeft(BORIS).toList())
    }

    /* ── Reports ── */

    @Test
    fun `a report is sent once, even after two quick taps`() = check {
        val model = model()
        watch(model.myReports)
        val answers = mutableListOf<String?>()
        repeat(2) { model.sendReport(ReportSubject(listing, "Борис"), ReportReason.SPAM, " Една и съща обява ", answers::add) }
        assertTrue(model.busy.value)
        runCurrent()
        assertEquals(listOf<String?>(null), answers)
        assertEquals(listOf(ContentReport(listing, ANNA, ReportReason.SPAM, "Една и съща обява")), database.reports.value)
        assertTrue(model.message.value!!.startsWith("Сигналът е изпратен."))
        assertFalse(model.busy.value)
    }

    @Test
    fun `what is missing in a report is said beside the form, not over the page`() = check {
        val model = model()
        watch(model.myReports)
        val answers = mutableListOf<String?>()
        model.sendReport(ReportSubject(listing, "Борис"), null, "", answers::add)
        runCurrent()
        assertEquals(listOf<String?>("Изберете причина"), answers)
        assertNull(model.message.value)

        database.failure = offline()
        model.sendReport(ReportSubject(listing, "Борис"), ReportReason.SPAM, "", answers::add)
        runCurrent()
        database.failure = SafetyRefusedException()
        model.sendReport(ReportSubject(listing, "Борис"), ReportReason.SPAM, "", answers::add)
        runCurrent()
        assertTrue(answers[1]!!.contains("интернет"))
        assertEquals("Сигналът не беше приет. Съдържанието може вече да е променено или изтрито.", answers[2])
        assertTrue(database.reports.value.isEmpty())
    }

    @Test
    fun `a person deletes their own report`() = check {
        database.reports.value = listOf(report(), ContentReport(listing, "vera", ReportReason.FRAUD))
        val model = model()
        watch(model.myReports)
        runCurrent()
        val mine = data(model.myReports.value)
        assertEquals(listOf(report()), mine)
        model.deleteReport(mine.single())
        runCurrent()
        assertEquals(listOf("vera"), database.reports.value.map { it.reporterId })
    }

    /* ── Moderation ── */

    @Test
    fun `every decision answers its report and leaves an entry`() = check {
        val model = model("moderator")
        watch(model.queue)
        val message = ReportTarget(ReportType.MESSAGE, "m1", "anna_boris", BORIS, "Обиди")
        val person = ReportTarget(ReportType.USER, BORIS, ownerId = BORIS, quote = "Борис")
        database.reports.value = listOf(report(listing), report(review), report(message), report(person))
        runCurrent()
        assertEquals(4, data(model.queue.value).size)

        model.hideListing(report(listing), "Измама с капаро")
        runCurrent()
        assertEquals("Обявата е скрита", model.message.value)
        model.removeReview(report(review), "Обиди")
        runCurrent()
        model.closeReport(report(person), "")
        runCurrent()
        model.rejectReport(report(message), "Няма обидни думи")
        runCurrent()

        assertEquals(0, data(model.queue.value).size)
        assertEquals(
            listOf(
                ModerationAction.LISTING_HIDDEN, ModerationAction.REVIEW_REMOVED, ModerationAction.REPORT_CLOSED,
                ModerationAction.REPORT_REJECTED
            ),
            database.decisions.map { it.action }
        )
        assertEquals("Няма обидни думи", database.reports.value.first { it.target == message }.decisionNote)
        assertEquals("Измама с капаро", data(model.queue.value).hidden.single().hiddenReason)
    }

    @Test
    fun `a hidden listing can be shown again`() = check {
        val model = model("moderator")
        watch(model.queue)
        database.hidden.value = listOf(ServiceListing(id = "l1", ownerId = BORIS, title = "Ремонт", hiddenByModerator = true))
        runCurrent()
        model.showListing(data(model.queue.value).hidden.single())
        runCurrent()
        assertTrue(database.hidden.value.isEmpty())
        assertEquals(ModerationAction.LISTING_SHOWN, database.decisions.single().action)
    }

    @Test
    fun `when another moderator was faster, the second one is told`() = check {
        val model = model("moderator")
        database.reports.value = listOf(report(status = ReportStatus.REJECTED))
        model.hideListing(report(), "Измама")
        runCurrent()
        assertEquals("Сигналът вече е приключен или изтрит.", model.message.value)
        assertTrue(database.decisions.isEmpty())
    }

    /* ── Terms of use ── */

    @Test
    fun `while the terms are not online nobody is asked`() = check {
        val model = model()
        assertEquals(TermsState.Open, model.terms.value)
        runCurrent()
        assertEquals(0, database.termsQuestions)
    }

    @Test
    fun `a person accepts the terms once, and the phone remembers it`() = check {
        val model = model(links = online)
        assertEquals(TermsState.Checking, model.terms.value)
        runCurrent()
        assertEquals(TermsState.Asked(), model.terms.value)

        model.acceptTerms()
        assertEquals(TermsState.Asked(isBusy = true), model.terms.value)
        runCurrent()
        assertEquals(TermsState.Open, model.terms.value)
        assertEquals(setOf(ANNA to "v1"), database.accepted)
        assertEquals(setOf(ANNA to "v1"), phone.remembered)

        // The next start does not ask the server at all.
        database.termsQuestions = 0
        val next = model(links = online)
        runCurrent()
        assertEquals(TermsState.Open, next.terms.value)
        assertEquals(0, database.termsQuestions)
    }

    @Test
    fun `accepted on another phone is enough, a new version is asked about again`() = check {
        database.accepted += ANNA to "v1"
        val known = model(links = online)
        val changed = model(links = online.copy(termsVersion = "v2"))
        runCurrent()
        assertEquals(TermsState.Open, known.terms.value)
        assertEquals(setOf(ANNA to "v1"), phone.remembered)
        assertEquals(TermsState.Asked(), changed.terms.value)
    }

    @Test
    fun `when the answer cannot be saved the person stays on the page and tries again`() = check {
        val model = model(links = online)
        runCurrent()
        database.failure = offline()
        model.acceptTerms()
        runCurrent()
        assertTrue((model.terms.value as TermsState.Asked).problem!!.contains("интернет"))
        assertTrue(phone.remembered.isEmpty())

        database.failure = null
        model.acceptTerms()
        runCurrent()
        assertEquals(TermsState.Open, model.terms.value)
    }

    @Test
    fun `without a connection the app opens and the question comes later`() = check {
        database.failure = offline()
        val model = model(links = online)
        runCurrent()
        assertEquals(TermsState.Open, model.terms.value)
        database.failure = null
        advanceTimeBy(HALF_A_MINUTE)
        assertEquals(TermsState.Asked(), model.terms.value)
    }
}

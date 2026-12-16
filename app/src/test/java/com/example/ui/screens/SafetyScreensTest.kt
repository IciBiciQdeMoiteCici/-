package com.example.ui.screens

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.remote.UserProfile
import com.example.data.safety.BlockedPerson
import com.example.data.safety.ContentReport
import com.example.data.safety.LegalLinks
import com.example.data.safety.ModerationWorkflow
import com.example.data.safety.ReportReason
import com.example.data.safety.ReportStatus
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.ui.DirectoryState
import com.example.ui.ReportSubject
import com.example.ui.TermsState
import com.example.ui.components.LegalLinkButtons
import com.example.ui.components.NO_APP_FOR_LINK
import com.example.ui.theme.UslugiTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val ANNA = "anna"
private const val BORIS = "boris"

/** The pages about reports, blocked people and the terms, with invented people. Runs on SDK 34 (see DirectoryScreensTest). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class SafetyScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** What was pressed, in order. */
    private val pressed = mutableListOf<String>()

    private val online = LegalLinks(privacy = "https://example.com/privacy", terms = "https://example.com/terms")

    private val listing = ReportTarget(ReportType.LISTING, "l1", ownerId = BORIS, quote = "Ремонт на покриви")
    private val message = ReportTarget(ReportType.MESSAGE, "m1", "anna_boris", BORIS, "Обидни думи")
    private val review = ReportTarget(ReportType.SERVICE_REVIEW, "r1", "l2", BORIS, "Лъжлив отзив")

    private fun show(content: @Composable () -> Unit) = compose.setContent { UslugiTheme { content() } }

    private fun scrollTo(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
    }

    private fun isAbsent(tag: String) = compose.onNodeWithTag(tag).assertDoesNotExist()

    private fun report(target: ReportTarget, status: ReportStatus = ReportStatus.PENDING, note: String = "", details: String = "") =
        ContentReport(target, ANNA, ReportReason.ABUSE, details, status, note)

    /* ── Sending a report ── */

    @Test
    fun `the form shows what is reported and who sees it`() {
        show { ReportScreen(ReportSubject(message, "Борис"), isWaiting = false, isBusy = false, onBack = {}, onSubmit = { _, _, _ -> }) }
        compose.onNodeWithText("Съобщение от Борис").assertExists()
        compose.onNodeWithTag("report_quote").assertTextEquals("Обидни думи")
        compose.onNode(hasText("Не казваме на другия човек кой го е подал", substring = true)).assertExists()
        compose.onNode(hasText("само това съобщение, а не целия разговор", substring = true)).assertExists()
        compose.onNode(hasText("112", substring = true)).assertExists()
    }

    @Test
    fun `while the earlier report waits no second one can be sent`() {
        show {
            ReportScreen(
                ReportSubject(listing, "Борис"), isWaiting = true, isBusy = false, onBack = {}, onSubmit = { _, _, _ -> },
                onOpenMyReports = { pressed += "mine" }
            )
        }
        compose.onNodeWithTag("report_waiting").assertExists()
        listOf("directory_form_submit", "report_reason_SPAM").forEach(::isAbsent)
        compose.onNodeWithTag("report_open_mine").performClick()
        assertEquals(listOf("mine"), pressed)
    }

    @Test
    fun `a report that was just sent is not called an earlier one`() {
        var isWaiting by mutableStateOf(false)
        show {
            ReportScreen(ReportSubject(listing, "Борис"), isWaiting, isBusy = false, onBack = {}, onSubmit = { _, _, _ -> isWaiting = true })
        }
        compose.onNodeWithTag("report_reason_SPAM").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()
        assertTrue(isWaiting)
        listOf("report_waiting", "directory_form_problem").forEach(::isAbsent)
        compose.onNodeWithTag("directory_form_submit").assertExists()
    }

    /* ── The person's own reports ── */

    @Test
    fun `an answered report shows the moderator's words`() {
        val reports = listOf(report(listing, ReportStatus.REJECTED, "Няма нарушение.", details = "Не дойде"), report(message))
        show { MyReportsScreen(DirectoryState.Ready(reports), isBusy = false, onBack = {}, onDelete = {}) }
        for (text in listOf("Отказан", "Отговор от модератор: Няма нарушение.", "Вие написахте: Не дойде", "„Ремонт на покриви“")) {
            compose.onNodeWithText(text).assertExists()
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Чака преглед"))
    }

    @Test
    fun `without the new rules or a connection the page says so`() {
        var state by mutableStateOf<DirectoryState<List<ContentReport>>>(DirectoryState.Unavailable)
        show { MyReportsScreen(state, isBusy = false, onBack = {}, onDelete = {}) }
        compose.onNodeWithText("Сигналите още не работят").assertExists()
        state = DirectoryState.Failed("Няма стабилна интернет връзка.")
        compose.onNodeWithText("Няма стабилна интернет връзка.").assertExists()
    }

    /* ── The moderators' section ── */

    private val actions = ReportActions(
        onHideListing = { report, reason -> pressed += "hide ${report.target.id}: $reason" },
        onRemoveReview = { report, reason -> pressed += "remove ${report.target.id}: $reason" },
        onClose = { report, answer -> pressed += "close ${report.target.id}: $answer" },
        onReject = { report, reason -> pressed += "reject ${report.target.id}: $reason" },
        onShowListing = { pressed += "show ${it.id}" },
        onOpenTarget = {},
        onOpenUser = {}
    )

    /** The list without its dialog, which Robolectric cannot show because of the text field in it. */
    private fun showQueue(vararg reports: ContentReport, user: String = "moderator", isBusy: Boolean = false): List<Question> {
        val asked = mutableListOf<Question>()
        show { LazyColumn { openReports(reports.toList(), user, isBusy, actions) { asked += it } } }
        return asked
    }

    @Test
    fun `each kind of report offers only what fits it`() {
        var target by mutableStateOf(listing)
        show { LazyColumn { openReports(listOf(report(target)), "moderator", isBusy = false, actions) {} } }
        compose.onNodeWithTag("report_hide").assertExists()
        isAbsent("report_remove_review")
        target = review
        compose.onNodeWithTag("report_remove_review").assertExists()
        isAbsent("report_hide")
        target = message
        listOf("report_hide", "report_remove_review").forEach(::isAbsent)
        listOf("report_close", "report_reject", "report_copy_account").forEach { compose.onNodeWithTag(it).assertExists() }
    }

    @Test
    fun `every decision is asked about first and then carries the moderator's words`() {
        val asked = showQueue(report(listing), report(review))
        for (tag in listOf("report_hide", "report_remove_review")) {
            scrollTo(tag)
            compose.onNodeWithTag(tag).performClick()
        }
        assertTrue("nothing is decided yet", pressed.isEmpty())
        assertEquals(listOf("Скрий обявата", "Премахни отзива"), asked.map { it.button })
        assertEquals("only the removal is final", listOf(false, true), asked.map { it.isDangerous })
        asked.forEach {
            assertTrue(it.needsReason)
            it.onConfirm("Причината")
        }
        assertEquals(listOf("hide l1: Причината", "remove r1: Причината"), pressed)
    }

    @Test
    fun `closing and refusing answer the person who reported`() {
        val asked = showQueue(report(message))
        compose.onNodeWithTag("report_close").performClick()
        compose.onNodeWithTag("report_reject").performClick()
        val (closing, rejecting) = asked
        assertEquals("Отговор до подателя", closing.reasonLabel)
        assertEquals("a polite answer is there already", ModerationWorkflow.CLOSED_ANSWER, closing.suggestedReason)
        assertEquals("a refusal is written by the moderator", "", rejecting.suggestedReason)
        closing.onConfirm("Спряхме профила.")
        rejecting.onConfirm("Няма нарушение.")
        assertEquals(listOf("close m1: Спряхме профила.", "reject m1: Няма нарушение."), pressed)
    }

    @Test
    fun `moderators cannot decide about themselves and do not learn who reported them`() {
        showQueue(report(listing, details = "Аз съм Анна и чаках два дни"), user = BORIS)
        compose.onNodeWithText(ModerationWorkflow.OWN_CASE).assertExists()
        listOf("report_hide", "report_close", "report_reject", "report_copy_account").forEach(::isAbsent)
        compose.onNodeWithText("Профил на подателя").assertDoesNotExist()
        compose.onNode(hasText("Анна", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `other moderators see the words and the profile of whoever reported`() {
        showQueue(report(listing, details = "Не дойде"))
        compose.onNodeWithText("Не дойде").assertExists()
        compose.onNodeWithText("Профил на подателя").assertExists()
    }

    @Test
    fun `the number of the account is copied for the owner of the app`() {
        showQueue(report(message))
        compose.onNodeWithTag("report_copy_account").performClick()
        compose.onNodeWithText("Номерът е копиран").assertExists()
        val clipboard = compose.activity.getSystemService(ClipboardManager::class.java)
        assertEquals(BORIS, clipboard.primaryClip!!.getItemAt(0).text.toString())
    }

    @Test
    fun `while a decision is being saved no second one can be made`() {
        showQueue(report(listing), isBusy = true)
        for (tag in listOf("report_hide", "report_close", "report_reject")) compose.onNodeWithTag(tag).assertIsNotEnabled()
    }

    /* ── Blocked people ── */

    @Test
    fun `somebody who has left can still be unblocked`() {
        show {
            BlockedPeopleScreen(
                DirectoryState.Ready(listOf(BlockedPerson(BORIS), BlockedPerson("vera"))), isBusy = false,
                observeProfile = { id -> flowOf(if (id == BORIS) UserProfile(displayName = "Борис Петров") else null) },
                onBack = {}, onOpenUser = {}, onUnblock = { id, name -> pressed += "$id $name" }
            )
        }
        compose.onNodeWithText("Борис Петров").assertExists()
        compose.onNodeWithTag("blocked_vera_unblock").performClick()
        assertEquals(listOf("vera Потребител"), pressed)
    }

    @Test
    fun `the profile card says how many people are blocked`() {
        var count by mutableStateOf(0)
        show { SafetyProfileCard(count, onOpenReports = { pressed += "reports" }, onOpenBlocked = { pressed += "blocked" }) }
        compose.onNodeWithText("Няма блокирани").assertExists()
        count = 2
        compose.onNodeWithText("Блокирани: 2").assertExists()
        compose.onNodeWithTag("profile_reports").performClick()
        compose.onNodeWithTag("profile_blocked").performClick()
        assertEquals(listOf("reports", "blocked"), pressed)
    }

    /* ── Terms of use ── */

    private fun showTerms(state: TermsState.Asked) = show {
        TermsScreen(
            online, state, onAccept = { pressed += "accept" }, onSignOut = { pressed += "sign out" }, onDeleteAccount = { pressed += "delete" }
        )
    }

    @Test
    fun `nobody goes on without accepting the terms, but everybody can leave`() {
        showTerms(TermsState.Asked())
        compose.onNodeWithTag("terms_continue").assertIsNotEnabled()
        compose.onNodeWithTag("terms_signout").performScrollTo().performClick()
        compose.onNodeWithTag("terms_delete_account").performScrollTo().performClick()
        assertEquals(listOf("sign out", "delete"), pressed)

        compose.onNodeWithTag("terms_accept").performScrollTo().performClick()
        compose.onNodeWithTag("terms_continue").assertIsEnabled().performClick()
        assertEquals("accept", pressed.last())
        compose.onNodeWithTag("legal_terms").performScrollTo().performClick()
        assertEquals(online.terms, shadowOf(compose.activity).nextStartedActivity.dataString)
    }

    @Test
    fun `an answer that was not saved is said on the page`() {
        showTerms(TermsState.Asked(problem = "Няма стабилна интернет връзка."))
        compose.onNodeWithText("Няма стабилна интернет връзка.").assertExists()
    }

    /* ── Links ── */

    @Test
    fun `links appear only for the pages that are online`() {
        var links by mutableStateOf(LegalLinks())
        show { Column { LegalLinkButtons(links) } }
        listOf("legal_privacy", "legal_terms").forEach(::isAbsent)
        links = LegalLinks(privacy = online.privacy)
        compose.onNodeWithTag("legal_privacy").performClick()
        isAbsent("legal_terms")
        assertEquals(online.privacy, shadowOf(compose.activity).nextStartedActivity.dataString)
        assertFalse("the app asks nobody to accept a page that is not there", links.hasTerms)
    }

    @Test
    fun `without a browser the person is told`() {
        shadowOf(compose.activity.application).checkActivities(true)
        show { Column { LegalLinkRows(online) } }
        compose.onNodeWithTag("legal_privacy").performClick()
        compose.onNodeWithText(NO_APP_FOR_LINK).assertExists()
    }
}

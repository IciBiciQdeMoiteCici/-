package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.directory.FakeDirectory
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.safety.BlockedPerson
import com.example.data.safety.ContentReport
import com.example.data.safety.FakeSafety
import com.example.data.safety.FakeTermsMemory
import com.example.data.safety.LegalLinks
import com.example.data.safety.ModerationAction
import com.example.data.safety.ReportReason
import com.example.data.safety.ReportTarget
import com.example.data.safety.ReportType
import com.example.data.safety.SafetyRefusedException
import com.example.ui.components.PersonSafety
import com.example.ui.theme.UslugiTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val ANNA = "anna"
private const val BORIS = "boris"
private const val MODERATOR = "moderator"
private const val HOME = "home"

/** Whole journeys through reports, decisions and blocked people, from the tap to what is stored. Runs on SDK 34 (see DirectoryScreensTest). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class SafetyNavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController
    private lateinit var safety: SafetyViewModel
    private val database = FakeSafety()

    /** The pages of the rest of the app that were asked for, in order. */
    private val opened = mutableListOf<String>()

    private val listing = ReportTarget(ReportType.LISTING, "l1", ownerId = BORIS, quote = "Ремонт на покриви")
    private val message = ReportTarget(ReportType.MESSAGE, "m1", "anna_boris", BORIS, "Обидни думи")
    private val aboutVera = ReportTarget(ReportType.PROFILE_REVIEW, "vera_$BORIS", ownerId = BORIS, quote = "Обиден отзив")

    @After
    fun tearDown() = safety.viewModelScope.cancel()

    private fun start(route: String, user: String = ANNA, subject: ReportSubject? = null) {
        safety = SafetyViewModel(database, user, FakeTermsMemory(), LegalLinks())
        if (subject != null) safety.startReport(subject)
        val directory = DirectoryViewModel(FakeDirectory(moderators = setOf(MODERATOR)), user, MutableStateFlow(emptyList()))
        val host = DirectoryHost(
            user, { flowOf(null) }, openUser = { opened += "user $it" }, openChat = { _, _, _ -> }, openSearch = {}, showMessage = {},
            safety = safety, openListing = { opened += "listing $it" }
        )
        compose.setContent {
            UslugiTheme {
                nav = rememberNavController()
                NavHost(nav, startDestination = HOME) {
                    composable(HOME) { Text("Начало") }
                    safetyRoutes(nav, safety, { id -> flowOf(UserProfile(userId = id, displayName = "Борис Петров")) }, { opened += "user $it" })
                    directoryRoutes(nav, directory, host)
                }
            }
        }
        compose.runOnIdle { nav.navigate(route) }
        compose.waitForIdle()
    }

    private fun route() = compose.runOnIdle { nav.currentDestination?.route }

    private fun tapInList(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
    }

    private fun report(target: ReportTarget) = ContentReport(target, ANNA, ReportReason.ABUSE)

    /* ── The person who reports ── */

    @Test
    fun `a report is sent with its reason and can be found and deleted again`() {
        start(SafetyRoutes.REPORT, subject = ReportSubject(message, "Борис"))
        compose.onNodeWithText("Обидни думи").assertExists()
        compose.onNodeWithTag("report_reason_ABUSE").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()
        assertEquals(listOf(ContentReport(message, ANNA, ReportReason.ABUSE)), database.reports.value)
        assertEquals("the person is back where they came from", HOME, route())

        compose.runOnIdle { nav.navigate(SafetyRoutes.MY_REPORTS) }
        compose.waitForIdle()
        compose.onNodeWithText("Чака преглед").assertExists()
        compose.onNodeWithTag("request_delete").performClick()
        compose.onNodeWithTag("my_reports_confirm_delete").performClick()
        compose.waitForIdle()
        assertTrue(database.reports.value.isEmpty())
        compose.onNodeWithText("Нямате сигнали").assertExists()
    }

    @Test
    fun `a report that was not sent stays on the page with the reason why`() {
        start(SafetyRoutes.REPORT, subject = ReportSubject(listing, "Борис"))
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Изберете причина").assertExists()

        compose.onNodeWithTag("report_reason_FRAUD").performScrollTo().performClick()
        compose.onNodeWithText("Изберете причина").assertDoesNotExist()
        compose.runOnIdle { database.failure = SafetyRefusedException() }
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()
        assertEquals(SafetyRoutes.REPORT, route())
        compose.onNode(hasText("Сигналът не беше приет", substring = true)).assertExists()
    }

    @Test
    fun `reporting the same thing again leads to the report that waits`() {
        database.reports.value = listOf(report(listing))
        start(SafetyRoutes.REPORT, subject = ReportSubject(listing, "Борис"))
        compose.onNodeWithTag("report_open_mine").performClick()
        compose.waitForIdle()
        assertEquals(SafetyRoutes.MY_REPORTS, route())
        compose.onNodeWithText("Чака преглед").assertExists()
        compose.onNodeWithTag("directory_page_back").performClick()
        compose.waitForIdle()
        assertEquals("not back to the form", HOME, route())
    }

    @Test
    fun `the form closes itself when it is not known any more what was to be reported`() {
        start(SafetyRoutes.REPORT)
        assertEquals(HOME, route())
    }

    /* ── The person who blocks ── */

    @Test
    fun `a blocked person is found by name and unblocked`() {
        database.blocked.value = mapOf(ANNA to listOf(BlockedPerson(BORIS)))
        start(SafetyRoutes.BLOCKED)
        compose.onNodeWithText("Борис Петров").performClick()
        compose.waitForIdle()
        assertEquals(listOf("user $BORIS"), opened)
        compose.onNodeWithTag("blocked_${BORIS}_unblock").performClick()
        compose.waitForIdle()
        assertTrue(database.blockedBy(ANNA).isEmpty())
        compose.onNodeWithText("Няма блокирани хора").assertExists()
    }

    @Test
    fun `every page about somebody knows whether they are blocked or have left`() {
        safety = SafetyViewModel(database, ANNA, FakeTermsMemory(), LegalLinks())
        var person by mutableStateOf(BORIS)
        var seen: PersonSafety? = null
        compose.setContent { seen = rememberPersonSafety(safety, person, "Борис") { opened += "report $person" } }
        compose.waitForIdle()
        assertFalse(seen!!.isBlocked || seen!!.hasLeft)

        compose.runOnIdle { seen!!.onBlock() }
        compose.waitForIdle()
        assertTrue(seen!!.isBlocked)
        compose.runOnIdle { seen!!.onUnblock() }
        compose.waitForIdle()
        assertFalse(seen!!.isBlocked)

        compose.runOnIdle { database.gone.value = setOf(BORIS) }
        compose.waitForIdle()
        assertTrue(seen!!.hasLeft)
        for (nobody in listOf(ANNA, "")) {
            compose.runOnIdle { person = nobody }
            compose.waitForIdle()
            assertNull("\"$nobody\"", seen)
        }
    }

    /* ── The moderator ── */

    // Hiding and refusing ask for a reason in a dialog with a text field, which Robolectric cannot show
    // (see DialogsTest). SafetyScreensTest covers those questions and SafetyViewModelTest what they do.
    @Test
    fun `a moderator finds a hidden listing with its reason and shows it again`() {
        database.reports.value = listOf(report(message))
        database.hidden.value = listOf(
            ServiceListing(id = "l1", ownerId = BORIS, title = "Ремонт на покриви", hiddenByModerator = true, hiddenReason = "Измама с капаро")
        )
        start(DirectoryRoutes.MODERATION, MODERATOR)
        compose.onNodeWithText("Сигнали (1)").assertExists()
        compose.onNodeWithTag("moderation_tab_hidden").performScrollTo().performClick()
        compose.onNodeWithText("Скрити (1)").assertExists()
        compose.onNodeWithText("Измама с капаро").assertExists()
        tapInList("listing_show")
        assertEquals("asked first", 1, database.hidden.value.size)
        compose.onNodeWithTag("moderation_question_confirm").performClick()
        compose.waitForIdle()
        assertTrue(database.hidden.value.isEmpty())
        assertEquals(ModerationAction.LISTING_SHOWN, database.decisions.single().action)
        compose.onNodeWithText("Няма чакащи").assertExists()
    }

    @Test
    fun `a report leads to the listing or to the right profile, never into a chat`() {
        database.reports.value = listOf(report(listing), report(message), report(aboutVera))
        start(DirectoryRoutes.MODERATION, MODERATOR)
        for (text in listOf("Отвори обявата", "Профил на автора", "Отвори профила")) {
            compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasText(text))
            compose.onNodeWithText(text).performClick()
            compose.waitForIdle()
        }
        assertEquals(listOf("listing l1", "user $BORIS", "user vera"), opened)
    }
}

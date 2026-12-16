package com.example.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.example.data.directory.ClaimStatus
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.FakeDirectory
import com.example.data.directory.PublicationStatus
import com.example.data.directory.RequestStatus
import com.example.data.directory.RequestType
import com.example.data.directory.ReusePermission
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.ui.theme.UslugiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Whole journeys through the directory's pages, from the tap to the stored record. Runs on SDK 34 (see DirectoryScreensTest). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DirectoryNavigationTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var nav: NavHostController

    // Ids made from a source's record id may hold characters that mean something in an address.
    private val id = "overture-places-08f/1 ?#"
    private val directory = FakeDirectory(
        listOf(
            DirectoryEntry(
                id = id, name = "Примерна фирма", category = DirectoryProfessions.byId("electrician")!!.category.name,
                professions = listOf("electrician"), city = "Варна", website = "https://example.com",
                sourceId = SourceRegistry.OVERTURE_PLACES, sourceRecordId = "r1", licenceRef = "CDLA-Permissive-2.0",
                reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION, importedOnDay = 20_800, lastVerifiedOnDay = 20_800,
                publication = PublicationStatus.APPROVED_TO_PUBLISH, verification = VerificationLevel.SOURCE_CHECKED
            )
        ),
        moderators = setOf("boss")
    )
    private val searches = mutableListOf<String>()

    private fun start(user: String, route: String) {
        val model = DirectoryViewModel(directory, user, MutableStateFlow(emptyList()))
        val host = DirectoryHost(
            user, { flowOf(null) }, {}, { _, _, _ -> }, {}, {}, homePlace = { "Варна" }, searchIn = { searches += it }
        )
        compose.setContent {
            UslugiTheme {
                nav = rememberNavController()
                NavHost(nav, startDestination = DirectoryRoutes.ABOUT) { directoryRoutes(nav, model, host) }
            }
        }
        compose.runOnIdle { nav.navigate(route) }
        compose.waitForIdle()
    }

    private fun route() = compose.runOnIdle { nav.currentDestination?.route }

    private fun tapInList(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `a claim goes from the business page to my requests, where its code stays visible`() {
        start("person", DirectoryRoutes.business(id))
        compose.onNodeWithText("Примерна фирма").assertExists()
        tapInList("directory_claim_button")
        compose.onNodeWithText("Управител").performScrollTo().performClick()
        compose.onNodeWithTag("claim_agree").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()

        val claim = directory.claims.value.single()
        assertEquals("person" to id, claim.userId to claim.entryId)
        assertEquals(ClaimStatus.UNCLAIMED, directory.entry(id).claim)
        assertEquals(DirectoryRoutes.MINE, route())
        compose.onNodeWithText(claim.code).assertExists()

        // Back leads to the business, not to the form that was already sent.
        compose.onNodeWithTag("directory_page_back").performClick()
        compose.waitForIdle()
        assertEquals("business/{id}", route())
        compose.onNodeWithText("Заявката ви се проверява").assertExists()
    }

    @Test
    fun `a moderator erases a business and its page closes itself`() {
        start("boss", DirectoryRoutes.business(id))
        tapInList("moderation_erase")
        compose.onNodeWithTag("moderation_confirm").performClick()
        compose.waitForIdle()
        assertEquals(PublicationStatus.REJECTED, directory.entry(id).publication)
        compose.onNodeWithText("Записът не е достъпен").assertExists()
    }

    @Test
    fun `from the front page to a service, a business and back`() {
        start("person", DirectoryRoutes.CATALOGUE)
        compose.onNodeWithTag("catalogue_search").performClick()
        assertEquals("the search starts in the same place", listOf("Варна"), searches)

        tapInList("catalogue_service_electrician")
        assertEquals(DirectoryRoutes.CATEGORY, route())
        compose.onNodeWithTag("browse_place").assertTextContains("Варна")
        tapInList("business_card_$id")
        assertEquals("business/{id}", route())
        compose.onNodeWithTag("business_back_btn").performClick()
        compose.waitForIdle()
        assertEquals(DirectoryRoutes.CATEGORY, route())
        compose.onNodeWithTag("directory_page_back").performClick()
        compose.waitForIdle()
        assertEquals(DirectoryRoutes.CATALOGUE, route())
    }

    @Test
    fun `the chosen city decides what the front page and its pages show`() {
        start("person", DirectoryRoutes.CATALOGUE)
        compose.onNodeWithTag("catalogue_places").performScrollToNode(hasTestTag("catalogue_place_Добрич"))
        compose.onNodeWithTag("catalogue_place_Добрич").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Още няма фирми в Добрич").assertExists()
        compose.onNodeWithText("Примерна фирма").assertDoesNotExist()
        tapInList("catalogue_category_${DirectoryProfessions.byId("electrician")!!.category.name}")
        compose.onNodeWithTag("browse_place").assertTextContains("Добрич")
        compose.onNodeWithText("Примерна фирма").assertDoesNotExist()
        compose.onNodeWithText("Виж в цялата страна").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Примерна фирма").assertExists()
    }

    @Test
    fun `visitors get no moderation tools`() {
        start("person", DirectoryRoutes.business(id))
        compose.onNodeWithTag("business_moderation").assertDoesNotExist()
    }

    @Test
    fun `a report is sent with its reason and the person returns to the business`() {
        start("person", DirectoryRoutes.request(id, RequestType.OBJECTION))
        compose.onNodeWithTag("request_reason_PERSONAL_DATA").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").performClick()
        compose.waitForIdle()
        assertEquals(RequestStatus.PENDING, directory.requests.value.single().status)
        assertTrue(directory.entry(id).isVisible)
        assertEquals(DirectoryRoutes.ABOUT, route())
    }
}

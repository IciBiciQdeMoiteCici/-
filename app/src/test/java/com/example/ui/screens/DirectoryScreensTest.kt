package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.directory.AuthorizedPhone
import com.example.data.directory.ClaimRequest
import com.example.data.directory.ClaimStatus
import com.example.data.directory.ContactBasis
import com.example.data.directory.DescriptionOrigin
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfession
import com.example.data.directory.DirectoryRank
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRequest
import com.example.data.directory.PhoneKind
import com.example.data.directory.PublicationStatus
import com.example.data.directory.RequestReason
import com.example.data.directory.RequestType
import com.example.data.directory.ReusePermission
import com.example.data.directory.ReviewSummary
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.data.directory.VerificationMethod
import com.example.ui.BusinessItem
import com.example.ui.BusinessPage
import com.example.ui.DirectoryListing
import com.example.ui.DirectoryState
import com.example.ui.ModerationQueue
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The directory's screens with invented businesses. Runs on SDK 34: Robolectric's SDK 36 sandbox needs Java 21. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DirectoryScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val imported = DirectoryEntry(
        id = "e1", name = "Примерна фирма", category = DirectoryProfessions.byId("electrician")!!.category.name, professions = listOf("electrician"),
        city = "Варна", website = "https://example.com", phone = AuthorizedPhone("+35952000000", ContactBasis.LICENSED_PROVIDER, PhoneKind.GEOGRAPHIC),
        sourceId = SourceRegistry.OVERTURE_PLACES, sourceRecordId = "r1", licenceRef = "CDLA-Permissive-2.0",
        reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION, importedOnDay = 20_800, lastVerifiedOnDay = 20_800,
        publication = PublicationStatus.APPROVED_TO_PUBLISH, verification = VerificationLevel.SOURCE_CHECKED
    )
    private val verified = imported.copy(
        claim = ClaimStatus.CLAIMED, ownerUserId = "owner", ownerVerifiedOnDay = 20_700, verification = VerificationLevel.OWNER_VERIFIED,
        description = "Изграждаме и ремонтираме електрически инсталации.", descriptionOrigin = DescriptionOrigin.SUPPLIED_BY_BUSINESS
    )

    private fun show(content: @Composable () -> Unit) = compose.setContent { UslugiTheme { content() } }

    private fun showBusiness(
        entry: DirectoryEntry,
        badges: List<DirectoryBadge> = listOf(DirectoryBadge.APPROVED),
        viewer: String = "visitor",
        actions: BusinessPageActions = BusinessPageActions(onBack = {})
    ) = show { BusinessScreen(DirectoryState.Ready(BusinessPage(entry, ReviewSummary(), emptyList(), badges)), viewer, actions) }

    private fun scrollTo(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
    }

    private fun isAbsent(tag: String) = compose.onNodeWithTag(tag).assertDoesNotExist()

    @Test
    fun `a public record says what it is and offers no chat, reviews or marks it has not earned`() {
        showBusiness(imported)
        compose.onNodeWithText("Публичен запис").assertExists()
        compose.onNodeWithText("052 000 000").assertExists()
        compose.onNodeWithTag("badge_APPROVED").assertExists()
        listOf("badge_VERIFIED", "badge_TRUSTED", "directory_message_button", "directory_owner_profile", "business_moderation").forEach(::isAbsent)
        compose.onAllNodesWithText("Отзиви", substring = false).fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        scrollTo("directory_claim_button")
        scrollTo("provenance_card")
        compose.onNode(hasText("Фирмата не е регистрирана в УслугиБГ", substring = true)).assertExists()
        compose.onNode(hasText("Лиценз: CDLA-Permissive-2.0", substring = true)).assertExists()
        scrollTo("directory_removal_button")
    }

    @Test
    fun `without a permitted contact the page says so instead of showing one`() {
        showBusiness(imported.copy(phone = null, website = ""))
        compose.onNodeWithTag("directory_no_contact").assertExists()
        listOf("directory_phone_row", "directory_website_row", "directory_call_button", "directory_website_button").forEach(::isAbsent)
    }

    @Test
    fun `a verified business can be messaged, and only its owner sees the edit button`() {
        showBusiness(verified, badges = listOf(DirectoryBadge.VERIFIED, DirectoryBadge.APPROVED))
        compose.onNodeWithText("Профил на фирмата").assertExists()
        compose.onNodeWithTag("badge_VERIFIED").assertExists()
        compose.onNodeWithTag("directory_message_button").assertExists()
        isAbsent("directory_edit_button")
        scrollTo("directory_owner_profile")
        isAbsent("directory_claim_button")
    }

    @Test
    fun `the owner edits and can ask for removal, but does not write to themselves`() {
        val asked = mutableListOf<RequestType>()
        showBusiness(verified, viewer = "owner", actions = BusinessPageActions(onBack = {}, onRequest = { asked += it }))
        compose.onNodeWithTag("directory_edit_button").assertExists()
        isAbsent("directory_message_button")
        compose.onNodeWithTag("directory_owner_removal").performClick()
        assertEquals(listOf(RequestType.REMOVAL), asked)
    }

    @Test
    fun `erasing asks first`() {
        var erased = 0
        showBusiness(imported, actions = BusinessPageActions(onBack = {}, moderation = ModerationActions({}, {}, {}, { erased++ })))
        scrollTo("business_moderation")
        compose.onNodeWithTag("moderation_erase").performClick()
        assertEquals(0, erased)
        compose.onNodeWithTag("moderation_confirm").performClick()
        assertEquals(1, erased)
    }

    @Test
    fun `a claim needs a role, a confirmation and for the register a company number`() {
        val sent = mutableListOf<List<Any>>()
        show { ClaimScreen(imported, isBusy = false, onBack = {}, onSubmit = { method, code, role, note, _ -> sent += listOf(method, code, role, note) }) }
        fun submit() = compose.onNodeWithTag("directory_form_submit").performClick()

        compose.onNodeWithTag("claim_method_REGISTRY_CONTACT").performScrollTo().performClick()
        submit()
        compose.onNodeWithTag("directory_form_problem").assertExists()
        compose.onNodeWithTag("claim_role").performScrollTo().performTextInput("Управител")
        submit()
        compose.onNodeWithTag("claim_agree").performScrollTo().performClick()
        submit()
        assertTrue("the company number is missing", sent.isEmpty())
        compose.onNodeWithTag("claim_note").performScrollTo().performTextInput("ЕИК 000000000")
        submit()
        val (method, code, role) = sent.single()
        assertEquals(VerificationMethod.REGISTRY_CONTACT, method)
        assertEquals("Управител", role)
        compose.onNodeWithText(code as String).assertExists()
    }

    @Test
    fun `a removal request needs a reason`() {
        var sent: Pair<RequestType, RequestReason?>? = null
        show { DirectoryRequestScreen(imported, RequestType.REMOVAL, isBusy = false, onBack = {}, onSubmit = { type, _, _, reason, _, _ -> sent = type to reason }) }
        compose.onNodeWithTag("directory_form_submit").performClick()
        assertNull(sent)
        compose.onNodeWithTag("request_reason_BUSINESS_CLOSED").performScrollTo().performClick()
        compose.onNodeWithTag("directory_form_submit").performClick()
        assertEquals(RequestType.REMOVAL to RequestReason.BUSINESS_CLOSED, sent)
    }

    private fun tab(state: DirectoryState<DirectoryListing>, profession: DirectoryProfession? = null, onSelect: (Boolean) -> Unit = {}) = DirectoryTab(
        selected = true, state = state, loadingMore = false, profession = profession, remoteOnly = false, onSelect = onSelect, onSelectProfession = {},
        onToggleRemote = {}, onRetry = {}, onLoadMore = {}, onOpenBusiness = {}, onOpenAbout = {}
    )

    private fun showResults(state: DirectoryState<DirectoryListing>) = show {
        LazyColumn { businessResults(tab(state), "", null, "Варна", {}, {}, {}, {}) }
    }

    private fun isMarked(tag: String) = compose.onNode(hasTestTag(tag), useUnmergedTree = true).assertExists()

    @Test
    fun `the top group appears only when somebody earned it`() {
        showResults(DirectoryState.Ready(DirectoryListing(items = listOf(BusinessItem(imported, badges = listOf(DirectoryBadge.APPROVED))), city = "Варна")))
        compose.onNodeWithText("Най-добре оценени").assertDoesNotExist()
        (1..3).forEach { compose.onNode(hasTestTag("medal_$it"), useUnmergedTree = true).assertDoesNotExist() }
        isMarked("badge_APPROVED")
        compose.onNode(hasTestTag("badge_TRUSTED"), useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("business_card_e1").assertExists()
        compose.onNodeWithTag("directory_attribution").assertExists()
    }

    @Test
    fun `the best rated lead the list with a medal, and every mark stays separate`() {
        val top = BusinessItem(
            verified.copy(id = "e2"), ReviewSummary(12, 4.8, 6, 20_800),
            listOf(DirectoryBadge.TRUSTED, DirectoryBadge.VERIFIED, DirectoryBadge.APPROVED), DirectoryRank(1, "Електротехници")
        )
        showResults(DirectoryState.Ready(DirectoryListing(featured = listOf(top), items = listOf(BusinessItem(imported)), city = "Варна")))
        compose.onNodeWithText("Най-добре оценени").assertExists()
        listOf("medal_1", "badge_TRUSTED", "badge_APPROVED").forEach(::isMarked)
        compose.onNode(hasText("Първо място · Електротехници", substring = true)).assertExists()
        compose.onNodeWithText("Други фирми").assertExists()
    }

    @Test
    fun `an empty result clears the filters, or leads to the listings when there are none`() {
        var cleared = 0
        var showsBusinesses = true
        var profession by mutableStateOf(DirectoryProfessions.byId("electrician"))
        show {
            LazyColumn {
                businessResults(
                    tab(DirectoryState.Ready(DirectoryListing()), profession) { showsBusinesses = it }, "", null, null, {}, {}, { cleared++ }, {}
                )
            }
        }
        scrollTo("directory_empty_action")
        compose.onNodeWithText("Изчисти филтрите").performClick()
        assertEquals("a chosen service alone counts as a filter", 1, cleared)

        profession = null
        compose.onNodeWithText("Виж обявите").performClick()
        assertFalse(showsBusinesses)
        assertEquals(1, cleared)
    }

    @Test
    fun `a refused directory points back to the listings`() {
        showResults(DirectoryState.Unavailable)
        compose.onNodeWithText("Каталогът не е достъпен в момента").assertExists()
        compose.onNodeWithTag("directory_show_listings").assertExists()
    }

    // A refusal opens a dialog with a text field, which Robolectric cannot show. That a refusal needs
    // a reason is tested in DirectoryWorkflowsTest.
    @Test
    fun `a moderator cannot approve their own claim, and approving asks first`() {
        val own = ClaimRequest("e1", "Моята фирма", "boss", VerificationMethod.WEBSITE_TOKEN, "UBG-ABCD2345", "Управител", submittedOnDay = 20_800)
        val other = own.copy(entryId = "e2", entryName = "Чужда фирма", userId = "person")
        var approved: ClaimRequest? = null
        val actions = QueueActions({ approved = it }, { _, _ -> }, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})
        show { DirectoryModerationScreen(DirectoryState.Ready(ModerationQueue(listOf(own, other), emptyList(), emptyList())), "boss", false, actions, {}) }
        compose.onNode(hasText("Това е вашата заявка", substring = true)).assertExists()

        scrollTo("claim_approve")
        compose.onNodeWithTag("claim_approve").performClick()
        assertNull("approving asks first", approved)
        compose.onNodeWithTag("moderation_question_confirm").performClick()
        assertEquals("person", approved?.userId)
    }

    @Test
    fun `while a decision is being saved no second one can be made`() {
        val request = DirectoryRequest("e1", "Примерна фирма", "person", RequestType.REMOVAL, reason = RequestReason.OWNER_REQUEST, submittedOnDay = 20_800)
        val actions = QueueActions({}, { _, _ -> }, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})
        show { DirectoryModerationScreen(DirectoryState.Ready(ModerationQueue(emptyList(), listOf(request), emptyList())), "boss", true, actions, {}) }
        compose.onNodeWithTag("moderation_tab_requests").performClick()
        listOf("request_hide", "request_erase", "request_close", "request_reject").forEach { compose.onNodeWithTag(it).assertIsNotEnabled() }
    }

    @Test
    fun `people who are not moderators see no queue`() {
        val actions = QueueActions({}, { _, _ -> }, {}, {}, {}, {}, { _, _ -> }, {}, {}, {})
        show { DirectoryModerationScreen(DirectoryState.Unavailable, "visitor", false, actions, {}) }
        compose.onNodeWithText("Нямате достъп").assertExists()
    }

    @Test
    fun `the explanation page shows the three marks and the criteria the code uses`() {
        show { DirectoryAboutScreen({}, {}, {}) }
        scrollTo("badge_APPROVED")
        DirectoryBadge.entries.forEach { compose.onNodeWithTag("badge_${it.name}").assertExists() }
        (1..3).forEach { compose.onNodeWithTag("medal_$it").assertExists() }
        assertEquals(3, DirectoryBadge.entries.map { it.meaning }.toSet().size)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Нужни са поне 3 отзива", substring = true))
        compose.onNode(hasText("Мястото не се купува. Отзиви от други сайтове не участват.")).assertExists()
    }
}

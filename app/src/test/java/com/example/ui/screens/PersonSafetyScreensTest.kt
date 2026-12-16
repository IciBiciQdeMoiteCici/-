package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.Order
import com.example.data.remote.OrderStatus
import com.example.data.remote.ProfileReview
import com.example.data.remote.Review
import com.example.data.remote.ServiceListing
import com.example.data.remote.UserProfile
import com.example.data.safety.DeletedPerson
import com.example.data.safety.LegalLinks
import com.example.ui.UiState
import com.example.ui.components.PersonSafety
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val ANNA = "anna"
private const val BORIS = "boris"

/**
 * What a listing, a profile, a chat and an order look like when the other person is blocked or has left,
 * or when a moderator has hidden something. Runs on SDK 34 (see DirectoryScreensTest).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class PersonSafetyScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** What was pressed, in order. */
    private val pressed = mutableListOf<String>()

    private val online = LegalLinks(privacy = "https://example.com/privacy", terms = "https://example.com/terms")
    private val ofBoris = ServiceListing(id = "l1", ownerId = BORIS, ownerName = "Борис Петров", title = "Ремонт на покриви")
    private val hidden = ofBoris.copy(active = false, hiddenByModerator = true, hiddenReason = "Измама с капаро.")

    private fun show(content: @Composable () -> Unit) = compose.setContent { UslugiTheme { content() } }

    private fun safety(isBlocked: Boolean = false, hasLeft: Boolean = false) = PersonSafety(
        onReport = { pressed += "report" }, onBlock = { pressed += "block" }, onUnblock = { pressed += "unblock" }, isBlocked, hasLeft
    )

    private fun press(tag: String) {
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun scrollTo(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
    }

    private fun isAbsent(tag: String) = compose.onNodeWithTag(tag).assertDoesNotExist()

    /* ── A listing ── */

    private fun showListing(
        service: ServiceListing? = ofBoris,
        viewer: String = ANNA,
        reviews: List<Review> = emptyList(),
        isMissing: Boolean = false,
        safety: PersonSafety? = safety()
    ) = show {
        ServiceDetailScreen(
            currentUserId = viewer, service = service, ownerPublicProfile = null, ownerRating = null, reviews = reviews, isFavorite = false,
            isSavingOrder = false, onBack = {}, onToggleFavorite = {}, onEditService = {}, onDeleteService = {}, onOpenOwnerProfile = {},
            onOpenChat = { _, _, _ -> }, onPlaceOrder = { _, _, _, _, _ -> }, onShowMessage = {}, isMissing = isMissing, safety = safety,
            onReportReview = { pressed += "review ${it.id}" }
        )
    }

    @Test
    fun `a visitor can report the listing and what others wrote about it`() {
        showListing(
            reviews = listOf(
                Review("r1", authorId = "vera", authorName = "Вера", comment = "Обидни думи"),
                Review("r2", authorId = ANNA, authorName = "Анна", comment = "Моят отзив"),
                Review("r3", authorId = "gosho", authorName = "Гошо", comment = "")
            )
        )
        scrollTo("detail_report")
        press("detail_report")
        scrollTo("report_review")
        assertEquals("only the review of somebody else with words in it", 1, compose.onAllNodesWithTag("report_review").fetchSemanticsNodes().size)
        press("report_review")
        assertEquals(listOf("report", "review r1"), pressed)
    }

    @Test
    fun `the owner of a hidden listing reads why and can only delete it`() {
        showListing(hidden, viewer = BORIS, safety = null)
        compose.onNodeWithText("Скрита от модератор").assertExists()
        compose.onNode(hasText("Причина: Измама с капаро. Никой друг не я вижда.", substring = true)).assertExists()
        compose.onNodeWithText("Изтрий обявата").assertExists()
        listOf("detail_edit_btn", "detail_report").forEach(::isAbsent)
    }

    @Test
    fun `a moderator sees a hidden listing but cannot order it`() {
        showListing(hidden, viewer = "moderator")
        compose.onNodeWithTag("detail_hidden").assertExists()
        compose.onNodeWithText("Докато обявата е скрита, никой не може да поръчва.").assertExists()
        isAbsent("detail_order_btn")
    }

    @Test
    fun `the listing of a blocked person offers only to unblock them`() {
        showListing(safety = safety(isBlocked = true))
        listOf("detail_order_btn", "detail_chat_btn").forEach(::isAbsent)
        press("detail_unblock")
        assertEquals(listOf("unblock"), pressed)
    }

    @Test
    fun `a listing that is gone says so instead of loading for ever`() {
        compose.mainClock.autoAdvance = false
        var isMissing by mutableStateOf(false)
        show {
            ServiceDetailScreen(
                currentUserId = ANNA, service = null, ownerPublicProfile = null, ownerRating = null, reviews = emptyList(), isFavorite = false,
                isSavingOrder = false, onBack = {}, onToggleFavorite = {}, onEditService = {}, onDeleteService = {}, onOpenOwnerProfile = {},
                onOpenChat = { _, _, _ -> }, onPlaceOrder = { _, _, _, _, _ -> }, onShowMessage = {}, isMissing = isMissing
            )
        }
        compose.mainClock.advanceTimeBy(500)
        isAbsent("detail_missing")
        isMissing = true
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("detail_missing").assertExists()
    }

    /* ── A profile ── */

    private fun showProfile(safety: PersonSafety, reviews: List<ProfileReview> = emptyList()) = show {
        PublicProfileScreen(
            currentUserId = ANNA, targetUserId = BORIS, publicProfile = UserProfile(userId = BORIS, displayName = "Борис Петров"),
            userListings = emptyList(), profileReviews = reviews, ownerRatings = emptyMap(), favoriteIds = emptySet(), isSavingReview = false,
            onBack = {}, onServiceClick = {}, onToggleFavorite = {}, onOpenChat = { _, _, _ -> }, onSubmitProfileReview = { _, _, _ -> },
            onDeleteProfileReview = {}, onShowMessage = {}, safety = safety, onReportReview = { pressed += "review ${it.id}" }
        )
    }

    @Test
    fun `a person is reported at once and blocked only after a question`() {
        showProfile(safety())
        press("person_menu")
        press("person_menu_report")
        press("person_menu")
        press("person_menu_block")
        assertEquals(listOf("report"), pressed)
        compose.onNodeWithText("Блокиране на Борис Петров").assertExists()
        press("person_block_confirm")
        assertEquals(listOf("report", "block"), pressed)
    }

    @Test
    fun `the profile of a blocked person shows no listings and offers to unblock`() {
        showProfile(safety(isBlocked = true))
        compose.onNodeWithText("Обявите са скрити").assertExists()
        press("public_profile_unblock")
        press("person_menu")
        press("person_menu_block")
        assertEquals("unblocking needs no question", listOf("unblock", "unblock"), pressed)
    }

    @Test
    fun `the profile of somebody who has left has nothing to press`() {
        showProfile(safety(hasLeft = true))
        compose.onNodeWithText("Профилът е изтрит").assertExists()
        listOf("person_menu", "public_profile_unblock").forEach(::isAbsent)
    }

    /* ── A chat ── */

    private val mine = ChatMessage("m1", senderId = ANNA, text = "Кога ще дойдете?")
    private val theirs = ChatMessage("m2", senderId = BORIS, text = "Обидни думи")

    private fun showChat(safety: PersonSafety = safety(), messages: List<ChatMessage> = listOf(mine, theirs)) = show {
        ChatThreadScreen(
            currentUserId = ANNA, peerId = BORIS, peerName = "Борис", serviceTitle = "Ремонт", messages = messages,
            onBack = { pressed += "back" }, onOpenPeerProfile = {}, onMarkAsRead = {}, onSendMessage = {}, safety = safety,
            onReportMessage = { pressed += "message ${it.id}" }
        )
    }

    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `one message is picked for the report, and only from the other person`() {
        showChat()
        isAbsent("chat_pick_m2")
        press("person_menu")
        press("person_menu_report")
        isAbsent("chat_pick_m1")
        isAbsent("chat_message_input")
        press("chat_pick_m2")
        assertEquals(listOf("message m2"), pressed)
        compose.onNodeWithTag("chat_message_input").assertExists()
    }

    @Test
    fun `back ends the choice and not the chat`() {
        showChat()
        press("person_menu")
        press("person_menu_report")
        back()
        compose.waitForIdle()
        assertTrue(pressed.isEmpty())
        isAbsent("chat_pick_m2")
        press("person_menu")
        press("person_menu_report")
        press("chat_pick_profile")
        assertEquals(listOf("report"), pressed)
        back()
        assertEquals(listOf("report", "back"), pressed)
    }

    @Test
    fun `while the other person has written nothing their profile is reported`() {
        showChat(messages = listOf(mine))
        press("person_menu")
        press("person_menu_report")
        assertEquals(listOf("report"), pressed)
    }

    @Test
    fun `a blocked person cannot be written to before they are unblocked`() {
        showChat(safety(isBlocked = true))
        isAbsent("chat_message_input")
        press("chat_unblock")
        assertEquals(listOf("unblock"), pressed)
    }

    @Test
    fun `nothing new is asked of a blocked person, but a finished job can still be confirmed and rated`() {
        fun confirmedBy(vararg people: String) = ChatThread(
            "anna_boris", listOf(ANNA, BORIS), completionConfirmedBy = people.toList(), completionRatedByUids = listOf(ANNA)
        )
        var thread by mutableStateOf(confirmedBy())
        show {
            ChatThreadScreen(
                currentUserId = ANNA, peerId = BORIS, peerName = "Борис", serviceTitle = "Ремонт", thread = thread, messages = listOf(theirs),
                onBack = {}, onOpenPeerProfile = {}, onMarkAsRead = {}, onSendMessage = {}, safety = safety(isBlocked = true)
            )
        }
        isAbsent("service_completion_banner")
        thread = confirmedBy(ANNA)
        isAbsent("service_completion_banner")
        thread = confirmedBy(BORIS)
        compose.onNodeWithTag("confirm_service_completed_btn").assertExists()
        thread = confirmedBy(ANNA, BORIS)
        compose.onNodeWithTag("open_completion_rating_btn").assertExists()
        isAbsent("mark_new_service_completed_btn")
    }

    @Test
    fun `a chat with somebody who has left says so and stays closed`() {
        showChat(safety(hasLeft = true), messages = emptyList())
        compose.onNodeWithText(DeletedPerson.MESSAGE).assertExists()
        compose.onNodeWithText("Разговорът е изтрит").assertExists()
        listOf("chat_message_input", "person_menu").forEach(::isAbsent)
    }

    /* ── An order ── */

    private fun showOrders(vararg orders: Order) = show {
        OrdersScreen(
            ANNA, UiState.Success(orders.toList()), onBack = {},
            onUpdateOrderStatus = { _, _ -> }, onSubmitReview = { _, _, _, _ -> }, onOpenChat = { _, _, _ -> }, onOpenService = { pressed += it }
        )
    }

    @Test
    fun `an order stays readable after the other person has left`() {
        val left = Order(
            id = "o1", serviceId = "l1", serviceTitle = "Ремонт на покриви", sellerId = DeletedPerson.ID, sellerName = DeletedPerson.NAME,
            buyerId = ANNA, buyerName = "Анна", status = OrderStatus.COMPLETED.name
        )
        showOrders(left, left.copy(id = "o2", sellerId = BORIS, sellerName = "Борис"))
        compose.onNode(hasText(DeletedPerson.NAME, substring = true)).assertExists()
        listOf("order_chat_o1", "order_review_o1").forEach(::isAbsent)
        compose.onNodeWithTag("orders_list").performScrollToNode(hasTestTag("order_card_o2"))
        listOf("order_chat_o2", "order_review_o2").forEach { compose.onNodeWithTag(it).assertExists() }
    }

    @Test
    fun `an order that names no listing opens none`() {
        val order = Order(id = "o1", serviceId = "l1", serviceTitle = "Ремонт на покриви", sellerId = BORIS, sellerName = "Борис", buyerId = ANNA)
        showOrders(order, order.copy(id = "o2", serviceId = "", serviceTitle = "Боядисване"))
        compose.onNodeWithText("Ремонт на покриви").performClick()
        compose.onNodeWithTag("orders_list").performScrollToNode(hasTestTag("order_card_o2"))
        compose.onNodeWithText("Боядисване").performClick()
        compose.waitForIdle()
        assertEquals(listOf("l1"), pressed)
    }

    /* ── The person's own profile and the sign-in page ── */

    private fun showOwnProfile(
        listings: List<ServiceListing> = emptyList(),
        reviews: List<ProfileReview> = emptyList(),
        links: LegalLinks = LegalLinks()
    ) = show {
        ProfileScreen(
            currentUserId = BORIS, userEmail = "boris@example.com", profile = UserProfile(userId = BORIS, displayName = "Борис Петров"),
            myServicesState = UiState.Success(listings), allServicesState = UiState.Success(emptyList()), profileReviews = reviews,
            ownerRatings = emptyMap(), favoriteIds = emptySet(), messagesCount = 0,
            onUpdateProfile = { _, _, _, _, _, _, _, _, _, _, _, _ -> }, onServiceClick = {}, onEditService = {}, onDeleteService = {},
            onToggleFavorite = {}, onNavigateToCreate = {}, onSignOut = {}, onReportReview = { pressed += "review ${it.id}" }, legalLinks = links
        )
    }

    @Test
    fun `in the list of own listings a hidden one can only be deleted`() {
        showOwnProfile(listOf(hidden))
        scrollTo("profile_delete_l1")
        compose.onNode(hasText("Причина: Измама с капаро.", substring = true)).assertExists()
        isAbsent("profile_edit_service_l1")
    }

    @Test
    fun `a review about oneself can be reported too`() {
        showOwnProfile(reviews = listOf(ProfileReview("boris_vera", targetUserId = BORIS, authorId = "vera", authorName = "Вера", comment = "Лъжа")))
        scrollTo("profile_reviews_tab")
        press("profile_reviews_tab")
        scrollTo("report_review")
        press("report_review")
        assertEquals(listOf("review boris_vera"), pressed)
    }

    @Test
    fun `the account card links to the pages that are online`() {
        showOwnProfile(links = online)
        scrollTo("profile_delete_account")
        compose.onNodeWithTag("legal_terms").assertExists()
        compose.onNodeWithTag("legal_privacy").performScrollTo()
        press("legal_privacy")
        assertEquals(online.privacy, shadowOf(compose.activity).nextStartedActivity.dataString)
    }

    @Test
    fun `the account card names no page that is not there yet`() {
        showOwnProfile()
        scrollTo("profile_delete_account")
        listOf("legal_privacy", "legal_terms").forEach(::isAbsent)
    }

    @Test
    fun `both pages can be read before signing in`() {
        show { AuthScreen(isLoading = false, errorMessage = null, onGoogleSignInClick = {}, legalLinks = online) }
        press("legal_terms")
        assertEquals(online.terms, shadowOf(compose.activity).nextStartedActivity.dataString)
        compose.onNodeWithTag("legal_privacy").assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp")
    fun `on a small phone with large letters everything before the sign-in can be reached`() {
        val longMessage = "Изтриването не завърши на този телефон. Влезте още веднъж със същия Google акаунт. ".repeat(2)
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.5f)) {
                AuthScreen(isLoading = false, errorMessage = longMessage, onGoogleSignInClick = { pressed += "google" }, legalLinks = online)
            }
        }
        compose.onNodeWithTag("legal_terms").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(online.terms, shadowOf(compose.activity).nextStartedActivity.dataString)
        compose.onNodeWithTag("auth_google_signin_btn").performScrollTo().performClick()
        assertEquals(listOf("google"), pressed)
    }
}

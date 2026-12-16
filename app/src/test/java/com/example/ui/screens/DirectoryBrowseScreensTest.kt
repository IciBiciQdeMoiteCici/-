package com.example.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.test.performScrollToNode
import com.example.data.directory.ContactBasis
import com.example.data.directory.AuthorizedPhone
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.DirectoryRank
import com.example.data.directory.PhoneKind
import com.example.data.directory.PublicationStatus
import com.example.data.directory.ReusePermission
import com.example.data.directory.ReviewSummary
import com.example.data.directory.SourceRegistry
import com.example.data.directory.VerificationLevel
import com.example.data.remote.ServiceCategory
import com.example.ui.BusinessItem
import com.example.ui.DirectoryListing
import com.example.ui.DirectoryOverview
import com.example.ui.DirectorySort
import com.example.ui.DirectoryState
import com.example.ui.theme.UslugiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The front page of the directory and the pages of a category and a settlement. Runs on SDK 34 (see DirectoryScreensTest). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DirectoryBrowseScreensTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val electrician = DirectoryProfessions.byId("electrician")!!

    private fun item(id: String, rank: DirectoryRank? = null) = BusinessItem(
        entry = DirectoryEntry(
            id = id, name = "Фирма $id", category = electrician.category.name, professions = listOf("electrician"), city = "Варна",
            website = "https://example.com", phone = AuthorizedPhone("+35952612734", ContactBasis.LICENSED_PROVIDER, PhoneKind.GEOGRAPHIC),
            sourceId = SourceRegistry.OVERTURE_PLACES, sourceRecordId = id, licenceRef = "CDLA-Permissive-2.0",
            reuse = ReusePermission.ALLOWED_BY_LICENCE_WITH_ATTRIBUTION, importedOnDay = 20_800, lastVerifiedOnDay = 20_800,
            publication = PublicationStatus.APPROVED_TO_PUBLISH, verification = VerificationLevel.SOURCE_CHECKED
        ),
        reviews = if (rank == null) ReviewSummary() else ReviewSummary(5, 4.8, 5, 20_800),
        badges = listOf(DirectoryBadge.APPROVED),
        rank = rank
    )

    private val overview = DirectoryOverview(
        place = "Варна", total = 2, isComplete = true, byCategory = mapOf(electrician.category.name to 2), byProfession = mapOf("electrician" to 2),
        recommended = listOf(item("1"), item("2")), newest = listOf(item("1"))
    )

    private val opened = mutableListOf<String>()

    private fun show(content: @Composable () -> Unit) = compose.setContent { UslugiTheme { content() } }

    private fun showCatalogue(place: String, state: DirectoryState<DirectoryOverview>) = show {
        DirectoryCatalogueScreen(
            place = place,
            state = state,
            actions = CatalogueActions(
                onBack = {}, onSearch = { opened += "search" }, onSelectPlace = { opened += it }, onOpenCategory = { opened += it.name },
                onOpenProfession = { opened += it.id }, onOpenPlace = { opened += "place" }, onOpenBusiness = { opened += it },
                onOpenAbout = { opened += "about" }, onRetry = { opened += "retry" }
            )
        )
    }

    private fun scrollTo(tag: String) {
        compose.onNode(hasScrollToNodeAction() and !hasAnyAncestor(hasScrollToNodeAction())).performScrollToNode(hasTestTag(tag))
    }

    private fun isAbsent(tag: String) = compose.onNodeWithTag(tag).assertDoesNotExist()

    @Test
    fun `without a settlement the page asks for one and shows no businesses or numbers`() {
        showCatalogue("", DirectoryState.Ready(overview))
        compose.onNodeWithText("Изберете населено място").assertExists()
        compose.onNodeWithText("2 фирми").assertDoesNotExist()
        listOf("catalogue_recommended", "catalogue_newest", "catalogue_top").forEach(::isAbsent)
        scrollTo("catalogue_whole_country")
        compose.onNodeWithTag("catalogue_whole_country").performClick()
        assertEquals(listOf("place"), opened)
    }

    @Test
    fun `the front page shows each row only when records fill it, and explains the empty top three`() {
        showCatalogue("Варна", DirectoryState.Ready(overview))
        compose.onNodeWithTag("catalogue_service_electrician").performClick()
        scrollTo("catalogue_recommended")
        compose.onNodeWithText("Препоръчани във Варна").assertExists()
        scrollTo("catalogue_open_place")
        compose.onNodeWithText("Виж всички (2)").performClick()
        isAbsent("catalogue_top")
        scrollTo("directory_no_ranking")
        scrollTo("catalogue_newest")
        scrollTo("catalogue_category_${ServiceCategory.entries.first().name}")
        isAbsent("catalogue_nearby")
        assertEquals(listOf("electrician", "place"), opened)
    }

    @Test
    fun `the first places have medals and need no explanation`() {
        showCatalogue("Варна", DirectoryState.Ready(overview.copy(topRated = listOf(item("3", DirectoryRank(1, electrician.label))))))
        scrollTo("catalogue_top")
        compose.onNode(hasTestTag("medal_1"), useUnmergedTree = true).assertExists()
        scrollTo("catalogue_open_place")
        isAbsent("directory_no_ranking")
    }

    @Test
    fun `numbers are left out when not everything was read`() {
        showCatalogue("София", DirectoryState.Ready(overview.copy(place = "София", isComplete = false)))
        compose.onNodeWithText("2 фирми").assertDoesNotExist()
        scrollTo("catalogue_open_place")
        compose.onNodeWithText("Виж всички").assertExists()
    }

    @Test
    fun `loading, a lost connection, a closed directory and saved data each say what they are`() {
        var state by mutableStateOf<DirectoryState<DirectoryOverview>>(DirectoryState.Loading)
        show {
            DirectoryCatalogueScreen(
                "Варна", state, CatalogueActions({}, {}, {}, {}, {}, {}, {}, {}, onRetry = { opened += "retry" })
            )
        }
        scrollTo("catalogue_loading")
        state = DirectoryState.Failed("Няма връзка")
        scrollTo("catalogue_retry")
        compose.onNodeWithTag("catalogue_retry").performClick()
        state = DirectoryState.Unavailable
        scrollTo("catalogue_retry")
        compose.onNodeWithText("Каталогът не е достъпен в момента").assertExists()
        state = DirectoryState.Ready(overview.copy(fromCache = true))
        scrollTo("directory_saved_note")
        assertEquals(listOf("retry"), opened)
    }

    private fun showBrowse(choice: BrowseChoice, state: DirectoryState<DirectoryListing>, changes: MutableList<BrowseChoice> = mutableListOf()) = show {
        DirectoryBrowseScreen(
            choice = choice, isCategoryPage = choice.category != null, state = state, loadingMore = false,
            actions = BrowseActions({}, { changes += it }, {}, { opened += "more" }, { opened += it }, {})
        )
    }

    @Test
    fun `a category page names its services and place, and an empty one leads to the whole country`() {
        val changes = mutableListOf<BrowseChoice>()
        val choice = BrowseChoice(category = electrician.category, profession = electrician, place = "Варна", sort = DirectorySort.NEWEST)
        showBrowse(choice, DirectoryState.Ready(DirectoryListing(city = "Варна")), changes)
        compose.onNodeWithText(electrician.category.shortName).assertExists()
        scrollTo("directory_empty_action")
        compose.onNodeWithTag("directory_empty_action").performClick()
        assertEquals(listOf(choice.copy(place = "")), changes)
    }

    @Test
    fun `an order by rating says when nobody has reviews`() {
        val listing = DirectoryListing(items = listOf(item("1"), item("2")), city = "Варна", sort = DirectorySort.RATING, hasRanking = true, hasMore = true)
        showBrowse(BrowseChoice(place = "Варна", sort = DirectorySort.RATING), DirectoryState.Ready(listing))
        compose.onNodeWithText("Фирми във Варна").assertExists() // once: the bar above says only "Варна"
        compose.onNode(hasText("още нямат отзиви", substring = true)).assertExists()
        scrollTo("directory_no_ranking")
        scrollTo("business_card_2")
        compose.onNodeWithTag("business_card_2").performClick()
        scrollTo("directory_load_more")
        compose.onNodeWithTag("directory_load_more").performClick()
        assertEquals(listOf("2", "more"), opened)
    }
}

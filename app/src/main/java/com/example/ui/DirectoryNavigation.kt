package com.example.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.directory.ClaimStatus
import com.example.data.directory.DirectoryFilter
import com.example.data.directory.DirectoryProfessions
import com.example.data.directory.RequestType
import com.example.data.location.BulgarianLocations
import com.example.data.remote.ServiceCategory
import com.example.data.remote.UserProfile
import com.example.data.safety.ReportType
import com.example.ui.screens.BrowseActions
import com.example.ui.screens.BrowseChoice
import com.example.ui.screens.BusinessPageActions
import com.example.ui.screens.BusinessScreen
import com.example.ui.screens.CatalogueActions
import com.example.ui.screens.ClaimScreen
import com.example.ui.screens.DirectoryAboutScreen
import com.example.ui.screens.DirectoryBrowseScreen
import com.example.ui.screens.DirectoryCatalogueScreen
import com.example.ui.screens.DirectoryModerationScreen
import com.example.ui.screens.DirectoryRequestScreen
import com.example.ui.screens.ModerationActions
import com.example.ui.screens.MyDirectoryRequestsScreen
import com.example.ui.screens.OwnerEditScreen
import com.example.ui.screens.QueueActions
import com.example.ui.screens.ReportActions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Addresses of the directory's pages. */
object DirectoryRoutes {
    /** The front page. Opened from Home and from the search. */
    const val CATALOGUE = "directory"
    const val ABOUT = "directory/about"
    const val MINE = "directory/mine"
    const val MODERATION = "directory/moderation"

    internal const val PLACE = "directory/place?place={place}"
    internal const val CATEGORY = "directory/category/{category}?service={service}&place={place}"

    /** Every business of a settlement, or of the whole country when [place] is empty. */
    fun place(place: String) = "directory/place?place=${Uri.encode(place)}"
    fun category(category: ServiceCategory, place: String, service: String = "") =
        "directory/category/${category.name}?service=${Uri.encode(service)}&place=${Uri.encode(place)}"

    fun business(id: String) = "business/${Uri.encode(id)}"
    fun claim(id: String) = "${business(id)}/claim"
    fun edit(id: String) = "${business(id)}/edit"
    fun request(id: String, type: RequestType) = "${business(id)}/request/${type.name}"
}

/** What the directory's pages need from the rest of the app. */
class DirectoryHost(
    val currentUserId: String,
    /** A registered user's public profile, shown on the business they verified. */
    val observeProfile: (userId: String) -> Flow<UserProfile?>,
    val openUser: (userId: String) -> Unit,
    val openChat: (userId: String, name: String, about: String) -> Unit,
    val openSearch: () -> Unit,
    val showMessage: (String) -> Unit,
    /** Reports about listings, people, messages and reviews share the moderators' page. */
    val safety: SafetyViewModel? = null,
    val openListing: (serviceId: String) -> Unit = {},
    /** The settlement in the person's profile: where the directory starts. */
    val homePlace: () -> String = { "" },
    /** The search screen with the cursor in the search box. */
    val searchIn: (place: String) -> Unit = {}
)

fun NavGraphBuilder.directoryRoutes(nav: NavController, directory: DirectoryViewModel, host: DirectoryHost) {

    fun open(route: String) = nav.navigate(route) { launchSingleTop = true }

    /** Goes back only if the person is still on that page: saving may finish after they left it. */
    fun leave(page: NavBackStackEntry, then: () -> Unit = {}) {
        if (nav.currentBackStackEntry?.id != page.id) return
        nav.popBackStack()
        then()
    }

    val withId = listOf(navArgument("id") { type = NavType.StringType })
    fun NavBackStackEntry.businessId() = arguments?.getString("id").orEmpty()

    composable(DirectoryRoutes.CATALOGUE) { page ->
        var place by rememberSaveable { mutableStateOf(host.homePlace().takeUnless(BulgarianLocations::isArea).orEmpty()) }
        val overview by directory.overview.collectAsStateWithLifecycle()
        LaunchedEffect(place) { if (place.isNotBlank()) directory.loadOverview(place) }
        DirectoryCatalogueScreen(
            place = place,
            state = overview,
            actions = CatalogueActions(
                onBack = { leave(page) },
                onSearch = { host.searchIn(place) },
                onSelectPlace = { place = it },
                onOpenCategory = { open(DirectoryRoutes.category(it, place)) },
                onOpenProfession = { open(DirectoryRoutes.category(it.category, place, it.id)) },
                onOpenPlace = { open(DirectoryRoutes.place(place)) },
                onOpenBusiness = { open(DirectoryRoutes.business(it)) },
                onOpenAbout = { open(DirectoryRoutes.ABOUT) },
                onRetry = { directory.loadOverview(place, again = true) }
            )
        )
    }

    fun optional(name: String) = navArgument(name) {
        type = NavType.StringType
        defaultValue = ""
    }
    composable(DirectoryRoutes.PLACE, listOf(optional("place"))) { page -> BrowsePage(directory, page, ::open) { leave(page) } }
    composable(
        DirectoryRoutes.CATEGORY,
        listOf(navArgument("category") { type = NavType.StringType }, optional("service"), optional("place"))
    ) { page -> BrowsePage(directory, page, ::open) { leave(page) } }

    composable("business/{id}", withId) { page ->
        val id = page.businessId()
        var attempt by rememberSaveable { mutableIntStateOf(0) }
        val state by remember(id, attempt) { directory.observeBusiness(id) }
            .collectAsStateWithLifecycle(initialValue = DirectoryState.Loading)
        val entry = (state as? DirectoryState.Ready)?.data?.entry
        val ownerId = entry?.takeIf { it.isOwnerVerified }?.ownerUserId.orEmpty()
        val owner by remember(ownerId) { if (ownerId.isBlank()) flowOf(null) else host.observeProfile(ownerId) }
            .collectAsStateWithLifecycle(initialValue = null)
        val myClaims by directory.myClaims.collectAsStateWithLifecycle()
        val isModerator by directory.isModerator.collectAsStateWithLifecycle()
        val isBusy by directory.busy.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { directory.checkRole() }

        BusinessScreen(
            state = state,
            currentUserId = host.currentUserId,
            owner = owner,
            myClaim = myClaims.firstOrNull { it.entryId == id },
            isBusy = isBusy,
            actions = BusinessPageActions(
                onBack = { leave(page) },
                onRetry = { attempt++ },
                onOpenAbout = { open(DirectoryRoutes.ABOUT) },
                onClaim = { open(DirectoryRoutes.claim(id)) },
                onOpenMyRequests = { open(DirectoryRoutes.MINE) },
                onRequest = { type -> open(DirectoryRoutes.request(id, type)) },
                onEdit = { open(DirectoryRoutes.edit(id)) },
                onOpenOwner = host.openUser,
                onMessageOwner = { userId, name -> host.openChat(userId, name, "Запитване към $name") },
                onShowMessage = host.showMessage,
                moderation = if (!isModerator || entry?.ownerUserId == host.currentUserId) null else ModerationActions(
                    onHide = { directory.hide(id) },
                    onPublish = { directory.publish(id) },
                    onRevokeOwner = { directory.revokeOwner(id) },
                    onErase = { directory.erase(id) }
                )
            )
        )
    }

    composable("business/{id}/claim", withId) { page ->
        BusinessGate(directory, host, page.businessId(), onBack = { leave(page) }) { business, isBusy ->
            ClaimScreen(
                entry = business.entry,
                isBusy = isBusy,
                onBack = { leave(page) },
                onSubmit = { method, code, role, note, onResult ->
                    directory.submitClaim(business.entry, method, code, role, note) { problem ->
                        onResult(problem)
                        // The next page shows the code again, with what to do with it.
                        if (problem == null) leave(page) { open(DirectoryRoutes.MINE) }
                    }
                }
            )
        }
    }

    composable(
        "business/{id}/request/{type}",
        withId + navArgument("type") { type = NavType.StringType }
    ) { page ->
        val type = RequestType.entries.firstOrNull { it.name == page.arguments?.getString("type") } ?: RequestType.CORRECTION
        BusinessGate(directory, host, page.businessId(), onBack = { leave(page) }) { business, isBusy ->
            val entry = business.entry
            DirectoryRequestScreen(
                entry = entry,
                initialType = type,
                isOwner = entry.claim == ClaimStatus.CLAIMED && entry.ownerUserId == host.currentUserId,
                isBusy = isBusy,
                onBack = { leave(page) },
                onSubmit = { chosen, field, value, reason, details, onResult ->
                    directory.submitRequest(entry, chosen, field, value, reason, details) { problem ->
                        onResult(problem)
                        if (problem == null) leave(page)
                    }
                }
            )
        }
    }

    composable("business/{id}/edit", withId) { page ->
        BusinessGate(directory, host, page.businessId(), onBack = { leave(page) }) { business, isBusy ->
            OwnerEditScreen(
                entry = business.entry,
                isBusy = isBusy,
                onBack = { leave(page) },
                onSave = { phone, website, description, area, onResult ->
                    directory.saveOwnDetails(business.entry, phone, website, description, area) { problem ->
                        onResult(problem)
                        if (problem == null) leave(page)
                    }
                }
            )
        }
    }

    composable(DirectoryRoutes.ABOUT) { page ->
        DirectoryAboutScreen(
            onBack = { leave(page) },
            onOpenMyRequests = { open(DirectoryRoutes.MINE) },
            onShowMessage = host.showMessage
        )
    }

    composable(DirectoryRoutes.MINE) { page ->
        val claims by directory.myClaims.collectAsStateWithLifecycle()
        val requests by directory.myRequests.collectAsStateWithLifecycle()
        val isBusy by directory.busy.collectAsStateWithLifecycle()
        MyDirectoryRequestsScreen(
            claims = claims,
            requests = requests,
            isBusy = isBusy,
            onBack = { leave(page) },
            onOpenBusiness = { open(DirectoryRoutes.business(it)) },
            onWithdrawClaim = directory::withdraw,
            onWithdrawRequest = directory::withdraw,
            onFindBusiness = host.openSearch
        )
    }

    composable(DirectoryRoutes.MODERATION) { page ->
        val queue by directory.queue.collectAsStateWithLifecycle()
        val isBusy by directory.busy.collectAsStateWithLifecycle()
        val reports = host.safety?.queue?.collectAsStateWithLifecycle()?.value
        val isDeciding = host.safety?.busy?.collectAsStateWithLifecycle()?.value == true
        DirectoryModerationScreen(
            state = queue,
            currentUserId = host.currentUserId,
            isBusy = isBusy || isDeciding,
            onBack = { leave(page) },
            reports = reports ?: DirectoryState.Loading,
            reportActions = host.safety?.let { reportActions(it, host) },
            actions = QueueActions(
                onApproveClaim = directory::approveClaim,
                onRejectClaim = directory::rejectClaim,
                onApplyCorrection = directory::applyCorrection,
                onHide = { directory.hide(it.entryId, it) },
                onErase = { directory.erase(it.entryId, it) },
                onCloseRequest = directory::closeRequest,
                onRejectRequest = directory::rejectRequest,
                onPublish = directory::publish,
                onOpenBusiness = { open(DirectoryRoutes.business(it)) },
                onOpenUser = host.openUser
            )
        )
    }
}

/** The page of a category or a settlement. What the person chose on it survives a trip to a business. */
@Composable
private fun BrowsePage(directory: DirectoryViewModel, page: NavBackStackEntry, open: (String) -> Unit, onBack: () -> Unit) {
    fun argument(name: String) = page.arguments?.getString(name).orEmpty()
    val fixedCategory = ServiceCategory.entries.firstOrNull { it.name == argument("category") }
    var category by rememberSaveable { mutableStateOf(fixedCategory?.name.orEmpty()) }
    var service by rememberSaveable { mutableStateOf(argument("service")) }
    var place by rememberSaveable { mutableStateOf(argument("place")) }
    var sort by rememberSaveable { mutableStateOf(DirectorySort.NAME) }
    val choice = BrowseChoice(
        category = ServiceCategory.entries.firstOrNull { it.name == category },
        profession = DirectoryProfessions.byId(service),
        place = place,
        sort = sort
    )
    LaunchedEffect(choice) {
        directory.browse(DirectoryFilter(category = choice.category, profession = choice.profession?.id, place = place), sort)
    }
    val state by directory.browsed.collectAsStateWithLifecycle()
    val loadingMore by directory.browsingMore.collectAsStateWithLifecycle()
    DirectoryBrowseScreen(
        choice = choice,
        isCategoryPage = fixedCategory != null,
        state = state,
        loadingMore = loadingMore,
        actions = BrowseActions(
            onBack = onBack,
            onChange = {
                category = it.category?.name.orEmpty()
                service = it.profession?.id.orEmpty()
                place = it.place
                sort = it.sort
            },
            onRetry = directory::retryBrowsing,
            onLoadMore = directory::browseMore,
            onOpenBusiness = { open(DirectoryRoutes.business(it)) },
            onOpenAbout = { open(DirectoryRoutes.ABOUT) }
        )
    )
}

private fun reportActions(safety: SafetyViewModel, host: DirectoryHost) = ReportActions(
    onHideListing = safety::hideListing,
    onRemoveReview = safety::removeReview,
    onClose = safety::closeReport,
    onReject = safety::rejectReport,
    onShowListing = safety::showListing,
    onOpenTarget = { target ->
        when (target.type) {
            ReportType.LISTING -> host.openListing(target.id)
            ReportType.SERVICE_REVIEW -> host.openListing(target.parentId)
            ReportType.USER, ReportType.MESSAGE, ReportType.PROFILE_REVIEW -> host.openUser(target.profileId)
        }
    },
    onOpenUser = host.openUser
)

/** A form opens only when its business is there; otherwise the business page's own message is shown. */
@Composable
private fun BusinessGate(
    directory: DirectoryViewModel,
    host: DirectoryHost,
    id: String,
    onBack: () -> Unit,
    form: @Composable (business: BusinessPage, isBusy: Boolean) -> Unit
) {
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val state by remember(id, attempt) { directory.observeBusiness(id) }
        .collectAsStateWithLifecycle(initialValue = DirectoryState.Loading)
    val isBusy by directory.busy.collectAsStateWithLifecycle()
    when (val current = state) {
        is DirectoryState.Ready -> form(current.data, isBusy)
        else -> BusinessScreen(
            state = current,
            currentUserId = host.currentUserId,
            actions = BusinessPageActions(onBack = onBack, onRetry = { attempt++ })
        )
    }
}

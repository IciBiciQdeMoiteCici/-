package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.directory.AuditAction
import com.example.data.directory.AuditEntry
import com.example.data.directory.AuditRole
import com.example.data.directory.ClaimRequest
import com.example.data.directory.ClaimWorkflow
import com.example.data.directory.CorrectableField
import com.example.data.directory.CorrectionWorkflow
import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryChange
import com.example.data.directory.DirectoryConflictException
import com.example.data.directory.DirectoryDays
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryFilter
import com.example.data.directory.DirectoryFinder
import com.example.data.directory.DirectoryMatches
import com.example.data.directory.DirectoryRank
import com.example.data.directory.DirectoryRanking
import com.example.data.directory.DirectoryRepository
import com.example.data.directory.DirectoryRequest
import com.example.data.directory.DirectoryUnavailableException
import com.example.data.directory.OwnerEdits
import com.example.data.directory.PublicationReview
import com.example.data.directory.RemovalWorkflow
import com.example.data.directory.RequestReason
import com.example.data.directory.RequestType
import com.example.data.directory.RequestWorkflow
import com.example.data.directory.ReviewSummary
import com.example.data.directory.ServiceArea
import com.example.data.directory.VerificationMethod
import com.example.data.directory.WorkflowResult
import com.example.data.remote.ProfileReview
import com.example.data.remote.friendlyFirestoreMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val HOME_ITEMS = 8
private const val SECTION_ITEMS = 8

/** How long a business counts as recently added. */
private const val NEW_DAYS = 60L

sealed interface DirectoryState<out T> {
    data object Loading : DirectoryState<Nothing>
    data class Ready<T>(val data: T) : DirectoryState<T>

    /** The database does not show this yet, or no longer. Not an error the person can fix. */
    data object Unavailable : DirectoryState<Nothing>
    data class Failed(val message: String) : DirectoryState<Nothing>
}

/** The front page of the directory for one settlement. */
data class DirectoryOverview(
    /** The settlement everything here is in. */
    val place: String,
    val total: Int,
    /** False when the settlement has more businesses than were read; then nothing is counted. */
    val isComplete: Boolean,
    val byCategory: Map<String, Int> = emptyMap(),
    val byProfession: Map<String, Int> = emptyMap(),
    /** Only businesses with a place among the first three of a service. Empty until real reviews earn one. */
    val topRated: List<BusinessItem> = emptyList(),
    val recommended: List<BusinessItem> = emptyList(),
    val newest: List<BusinessItem> = emptyList(),
    /** Businesses around [place], when it has few of its own. */
    val nearby: List<BusinessItem> = emptyList(),
    val fromCache: Boolean = false
)

data class DirectoryHome(val place: String, val items: List<BusinessItem>, val inPlace: Boolean)

data class BusinessPage(
    val entry: DirectoryEntry,
    val reviews: ReviewSummary,
    val latestReviews: List<ProfileReview>,
    val badges: List<DirectoryBadge>,
    val rank: DirectoryRank? = null
)

data class ModerationQueue(
    val claims: List<ClaimRequest>,
    val requests: List<DirectoryRequest>,
    val hidden: List<DirectoryEntry>
) {
    val size: Int get() = claims.size + requests.size
}

/**
 * Everything the directory screens show and do. Rankings and badges are worked out here from the
 * stored records and the reviews already on the device, so they follow every change at once.
 */
class DirectoryViewModel(
    private val repository: DirectoryRepository,
    private val currentUserId: String,
    private val reviews: StateFlow<List<ProfileReview>>,
    private val today: () -> Long = { DirectoryDays.today() }
) : ViewModel() {

    private val finder = DirectoryFinder(repository)

    private fun feed() = DirectoryFeed(viewModelScope, finder, reviews, today, ::load) { _message.value = problemOf(it) }

    /* ── Search: the "Фирми" half of the search screen ── */

    private val searchFeed = feed()
    val listing: StateFlow<DirectoryState<DirectoryListing>> get() = searchFeed.listing
    val loadingMore: StateFlow<Boolean> get() = searchFeed.loadingMore

    fun search(filter: DirectoryFilter, sort: DirectorySort = DirectorySort.NAME) = searchFeed.search(filter, sort)
    fun retry() = searchFeed.retry()
    fun loadMore() = searchFeed.loadMore()

    /* ── Browsing: the page of one category or one settlement, apart from the search ── */

    private val browseFeed = feed()
    val browsed: StateFlow<DirectoryState<DirectoryListing>> get() = browseFeed.listing
    val browsingMore: StateFlow<Boolean> get() = browseFeed.loadingMore

    fun browse(filter: DirectoryFilter, sort: DirectorySort = DirectorySort.NAME) = browseFeed.search(filter, sort)
    fun retryBrowsing() = browseFeed.retry()
    fun browseMore() = browseFeed.loadMore()

    /* ── The directory's front page ── */

    /** [verified] holds every verified business there, even when [matches] stops earlier. */
    private class OverviewEntries(val matches: DirectoryMatches, val verified: List<DirectoryEntry>)

    private val overviewEntries = MutableStateFlow<DirectoryState<OverviewEntries>>(DirectoryState.Loading)
    private var overviewFor: String? = null
    private var overviewJob: Job? = null

    /** What one settlement has to offer. Everything on it comes from the records that were read for it. */
    val overview: StateFlow<DirectoryState<DirectoryOverview>> =
        combine(overviewEntries, reviews) { state, all -> state.map { overviewOf(it, BusinessItems(all, today())) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(DIRECTORY_KEEP_LISTENING_MS), DirectoryState.Loading)

    /** Reads a settlement once; opening the page again costs nothing until something changes. */
    fun loadOverview(place: String, again: Boolean = false) {
        if (again) finder.forget()
        if (!again && overviewFor == place && overviewEntries.value !is DirectoryState.Failed) return
        overviewFor = place
        overviewJob?.cancel()
        overviewJob = viewModelScope.launch {
            overviewEntries.value = DirectoryState.Loading
            overviewEntries.value = load {
                val matches = finder.findAll(DirectoryFilter(place = place))
                val city = matches.plan.city
                OverviewEntries(matches, if (city.isEmpty() || matches.entries.isEmpty()) emptyList() else finder.verifiedIn(city))
            }
        }
    }

    private fun overviewOf(found: OverviewEntries, build: BusinessItems): DirectoryOverview {
        val matches = found.matches
        val isComplete = matches.next == null
        val here = (matches.entries + found.verified).distinctBy { it.id }
        val ranks = DirectoryRanking.ranksByService(found.verified, build::reviewsOf, build.today)
        val topApproved = DirectoryRanking.topApprovedIds(here, build::reviewsOf, build.today)
        val nearbyApproved = DirectoryRanking.topApprovedIds(matches.elsewhere, build::reviewsOf, build.today)
        // With a part of them missing nobody can say which ones are the newest.
        val newest = here.filter { isComplete && build.today - addedOn(it) <= NEW_DAYS }
            .sortedWith(
                compareByDescending<DirectoryEntry> { it.rating }
                    .thenByDescending(::addedOn)
                    .thenBy { DirectoryRanking.turnOf(it.id, build.today) }
                    .thenBy { it.id }
            )
        val recommended = DirectoryRanking.recommended(here, ranks, build::reviewsOf, build.today).take(SECTION_ITEMS)
        return DirectoryOverview(
            place = matches.plan.city,
            total = here.size,
            isComplete = isComplete,
            byCategory = here.groupingBy { it.category }.eachCount(),
            byProfession = here.flatMap { it.professions }.groupingBy { it }.eachCount(),
            topRated = here.filter { it.id in ranks }.map { build.item(it, ranks[it.id], isTopApproved = it.id in topApproved) }
                .sortedWith(
                    compareByDescending<BusinessItem> { it.entry.rating }
                        .thenBy { it.rank?.place }
                        .thenByDescending { DirectoryRanking.score(it.entry, it.reviews) }
                )
                .take(SECTION_ITEMS),
            recommended = recommended.map { build.item(it, ranks[it.id], isTopApproved = it.id in topApproved) },
            // Those already recommended above come last, so the two rows do not show the same names.
            newest = newest.sortedBy { it in recommended }.take(SECTION_ITEMS).map { build.item(it, ranks[it.id], isTopApproved = it.id in topApproved) },
            nearby = matches.elsewhere.take(SECTION_ITEMS).map { build.item(it, isTopApproved = it.id in nearbyApproved) },
            fromCache = matches.fromCache
        )
    }

    /* ── Home ── */

    private class HomeEntries(val place: String, val entries: List<DirectoryEntry>, val verified: List<DirectoryEntry>, val inPlace: Boolean)

    private val homeEntries = MutableStateFlow<HomeEntries?>(null)
    private var homeFor: Pair<String, Set<String>>? = null

    /** Null until the directory answers, so nothing is announced that cannot be opened. */
    val home: StateFlow<DirectoryHome?> =
        combine(homeEntries, reviews) { found, all ->
            if (found == null) return@combine null
            val build = BusinessItems(all, today())
            val ranks = DirectoryRanking.ranksByService(found.verified, build::reviewsOf, build.today)
            val topApproved = DirectoryRanking.topApprovedIds(found.entries, build::reviewsOf, build.today)
            DirectoryHome(
                place = found.place,
                items = found.entries.map { build.item(it, ranks[it.id], isTopApproved = it.id in topApproved) }
                    .sortedWith(
                        compareByDescending<BusinessItem> { it.entry.rating }
                            .thenBy { it.rank?.place ?: Int.MAX_VALUE }
                            .thenByDescending { DirectoryRanking.effectiveRating(it.entry, it.reviews) }
                    ),
                inPlace = found.inPlace
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(DIRECTORY_KEEP_LISTENING_MS), null)

    fun loadHome(city: String, interests: Set<String>) {
        val key = city to interests
        if (homeFor == key) return
        homeFor = key
        viewModelScope.launch {
            val found = load { finder.findAll(DirectoryFilter(place = city)) }
            if (found !is DirectoryState.Ready) {
                homeFor = null
                return@launch
            }
            val matches = found.data
            val inPlace = matches.entries.isNotEmpty()
            val verified = if (matches.plan.city.isEmpty()) DirectoryState.Ready(emptyList()) else load { finder.verifiedIn(matches.plan.city) }
            val verifiedEntries = (verified as? DirectoryState.Ready)?.data.orEmpty()
            homeEntries.value = HomeEntries(
                place = matches.plan.city,
                entries = (verifiedEntries + if (inPlace) matches.entries else matches.elsewhere)
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<DirectoryEntry> { it.rating }
                            .thenByDescending { it.category in interests }
                    ),
                verified = verifiedEntries,
                inPlace = inPlace
            )
        }
    }

    /* ── One business ── */

    fun observeBusiness(id: String): Flow<DirectoryState<BusinessPage>> = flow {
        var rivals: List<DirectoryEntry>? = null
        var categoryRivals: List<DirectoryEntry>? = null
        emitAll(
            combine(repository.observeEntry(id), reviews) { entry, all ->
                if (entry == null || entry.name.isBlank()) return@combine DirectoryState.Unavailable
                val build = BusinessItems(all, today())
                val own = build.reviewsOf(entry.ownerUserId)
                // Comparing costs reads, so it happens only for a business that could be in the top three.
                if (rivals == null && DirectoryRanking.canBeFeatured(entry, own, build.today)) {
                    rivals = (load { finder.rivalsOf(entry) } as? DirectoryState.Ready)?.data
                }
                if (categoryRivals == null && DirectoryRanking.isApproved(entry, build.today) && (entry.rating > 0.0 || own.count > 0)) {
                    categoryRivals = (load { finder.categoryRivalsOf(entry) } as? DirectoryState.Ready)?.data
                }
                val isTopApproved = entry.id in DirectoryRanking.topApprovedIds(
                    (categoryRivals.orEmpty() + entry).distinctBy { it.id },
                    build::reviewsOf,
                    build.today
                )
                DirectoryState.Ready(
                    BusinessPage(
                        entry = entry,
                        reviews = own,
                        latestReviews = if (!entry.isOwnerVerified) emptyList() else {
                            all.filter { it.targetUserId == entry.ownerUserId }
                                .sortedByDescending { (it.updatedAt ?: it.createdAt)?.seconds ?: 0L }.take(3)
                        },
                        badges = DirectoryRanking.badgesOf(entry, own, build.today, isTopApproved = isTopApproved),
                        rank = DirectoryRanking.ranksByService(rivals.orEmpty(), build::reviewsOf, build.today)[entry.id]
                    )
                )
            }
        )
    }.catch { emit(stateOf(it)) }

    /* ── The person's own claims and requests ── */

    val myClaims: StateFlow<List<ClaimRequest>> = repository.observeMyClaims(currentUserId).orEmpty()
    val myRequests: StateFlow<List<DirectoryRequest>> = repository.observeMyRequests(currentUserId).orEmpty()

    private fun <T> Flow<List<T>>.orEmpty(): StateFlow<List<T>> =
        catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(DIRECTORY_KEEP_LISTENING_MS), emptyList())

    fun submitClaim(entry: DirectoryEntry, method: VerificationMethod, code: String, role: String, note: String, onResult: (String?) -> Unit) =
        act("Заявката е изпратена за проверка", onResult) {
            val claim = ClaimRequest(entry.id, entry.name, currentUserId, method, code, role, note, today())
            repository.submitClaim(ClaimWorkflow.submit(entry, claim).orRefuse())
        }

    fun submitRequest(
        entry: DirectoryEntry,
        type: RequestType,
        field: CorrectableField?,
        value: String,
        reason: RequestReason?,
        details: String,
        onResult: (String?) -> Unit
    ) = act("Заявката е изпратена до модераторите", onResult) {
        val request = DirectoryRequest(entry.id, entry.name, currentUserId, type, field, value, reason, details, today())
        repository.submitRequest(RequestWorkflow.submit(entry, request).orRefuse())
    }

    fun withdraw(claim: ClaimRequest) = act("Заявката е изтрита") { repository.withdraw(claim) }

    fun withdraw(request: DirectoryRequest) = act("Заявката е изтрита") { repository.withdraw(request) }

    fun saveOwnDetails(
        entry: DirectoryEntry,
        phone: String,
        website: String,
        description: String,
        serviceArea: ServiceArea,
        onResult: (String?) -> Unit
    ) = act("Промените са запазени", onResult) {
        val changed = OwnerEdits.save(entry, currentUserId, phone, website, description, serviceArea, today()).orRefuse()
        repository.save(DirectoryChange(entry, changed, audit = AuditEntry(AuditAction.OWNER_EDITED, entry.id, currentUserId, AuditRole.OWNER)))
    }

    /* ── Moderation. The database checks the role again; hiding the screens is only a convenience. ── */

    private val _isModerator = MutableStateFlow(false)
    val isModerator: StateFlow<Boolean> = _isModerator.asStateFlow()
    private var roleChecked = false

    /** Asks once per session. After a lost connection it asks again the next time a screen needs to know. */
    fun checkRole() {
        if (roleChecked) return
        roleChecked = true
        viewModelScope.launch {
            when (val found = load { repository.isModerator(currentUserId) }) {
                is DirectoryState.Ready -> _isModerator.value = found.data
                is DirectoryState.Failed -> roleChecked = false
                else -> Unit
            }
        }
    }

    val queue: StateFlow<DirectoryState<ModerationQueue>> =
        combine(repository.observeOpenClaims(), repository.observeOpenRequests(), repository.observeHiddenEntries(), ::ModerationQueue)
            .map<ModerationQueue, DirectoryState<ModerationQueue>> { DirectoryState.Ready(it) }
            .catch { emit(stateOf(it)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(DIRECTORY_KEEP_LISTENING_MS), DirectoryState.Loading)

    fun approveClaim(claim: ClaimRequest) = moderate("Собственикът е потвърден", claim.entryId) { entry ->
        val (owned, decided) = ClaimWorkflow.approve(entry, claim, currentUserId, today()).orRefuse()
        DirectoryChange(entry, owned, claim = decided, audit = audit(AuditAction.CLAIM_APPROVED, entry.id, claim.id))
    }

    fun rejectClaim(claim: ClaimRequest, reason: String) = act("Заявката е отказана") {
        val decided = ClaimWorkflow.reject(claim, today(), reason).orRefuse()
        repository.save(DirectoryChange(claim = decided, audit = audit(AuditAction.CLAIM_REJECTED, claim.entryId, claim.id)))
    }

    fun applyCorrection(request: DirectoryRequest) = moderate("Корекцията е приложена", request.entryId) { entry ->
        val (corrected, decided) = CorrectionWorkflow.apply(entry, request, today()).orRefuse()
        DirectoryChange(entry, corrected, request = decided, audit = audit(AuditAction.CORRECTION_APPLIED, entry.id, request.id))
    }

    fun rejectRequest(request: DirectoryRequest, reason: String) = act("Заявката е отказана") {
        notMine(repository.observeEntry(request.entryId).first())
        val decided = RequestWorkflow.reject(request, today(), reason).orRefuse()
        repository.save(DirectoryChange(request = decided, audit = audit(AuditAction.REQUEST_REJECTED, request.entryId, request.id)))
    }

    fun closeRequest(request: DirectoryRequest) = act("Заявката е приключена") {
        notMine(repository.observeEntry(request.entryId).first())
        val decided = RequestWorkflow.close(request, today()).orRefuse()
        repository.save(DirectoryChange(request = decided, audit = audit(AuditAction.REQUEST_CLOSED, request.entryId, request.id)))
    }

    /** Hides the business while something is being checked. The request stays open until it is decided. */
    fun hide(entryId: String, request: DirectoryRequest? = null) = moderate("Записът е скрит", entryId) { entry ->
        DirectoryChange(entry, RemovalWorkflow.restrict(entry).orRefuse(), audit = audit(AuditAction.RESTRICTED, entry.id, request?.id.orEmpty()))
    }

    fun publish(entryId: String) = moderate("Записът е публикуван", entryId) { entry ->
        DirectoryChange(entry, PublicationReview.approve(entry, today()).orRefuse(), audit = audit(AuditAction.APPROVED, entry.id))
    }

    fun erase(entryId: String, request: DirectoryRequest? = null) = moderate("Данните на фирмата са изтрити", entryId) { entry ->
        DirectoryChange(
            before = entry,
            after = RemovalWorkflow.erase(entry, today()).orRefuse(),
            request = request?.let { RequestWorkflow.close(it, today()).orRefuse() },
            endedClaimId = claimOf(entry),
            audit = audit(AuditAction.REMOVED, entry.id, request?.id.orEmpty())
        )
    }

    fun revokeOwner(entryId: String) = moderate("Управлението е отнето и записът е скрит за проверка", entryId) { entry ->
        DirectoryChange(
            before = entry,
            after = ClaimWorkflow.revoke(entry).orRefuse(),
            endedClaimId = claimOf(entry),
            audit = audit(AuditAction.OWNERSHIP_REVOKED, entry.id)
        )
    }

    private fun claimOf(entry: DirectoryEntry): String? =
        entry.ownerUserId.takeIf { it.isNotBlank() }?.let { ClaimRequest.idOf(entry.id, it) }

    private fun audit(action: AuditAction, entryId: String, requestId: String = "") =
        AuditEntry(action, entryId, currentUserId, AuditRole.MODERATOR, requestId)

    /** Decides on the record as it is stored now, not as the list showed it. */
    private fun moderate(done: String, entryId: String, decide: (DirectoryEntry) -> DirectoryChange) = act(done) {
        val entry = repository.observeEntry(entryId).first() ?: throw Refusal("Записът не е намерен")
        notMine(entry)
        repository.save(decide(entry))
    }

    /** Nobody moderates their own business. The security rules refuse it too. */
    private fun notMine(entry: DirectoryEntry?) {
        if (entry?.ownerUserId == currentUserId) throw Refusal("Това е вашата фирма. Друг модератор трябва да реши.")
    }

    /* ── Running actions ── */

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    private class Refusal(override val message: String) : Exception(message)

    private fun <T> WorkflowResult<T>.orRefuse(): T = when (this) {
        is WorkflowResult.Done -> value
        is WorkflowResult.Refused -> throw Refusal(reason)
    }

    /** [onResult] gets null when it worked, or the problem to show beside the form. */
    private fun act(done: String, onResult: ((String?) -> Unit)? = null, block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val result = load { block() }
            _busy.value = false
            if (result is DirectoryState.Ready) {
                finder.forget()
                homeFor = null
                overviewFor = null
                _message.value = done
                onResult?.invoke(null)
            } else {
                val problem = problemOf(result)
                if (onResult != null) onResult(problem) else _message.value = problem
            }
        }
    }

    private suspend fun <T> load(block: suspend () -> T): DirectoryState<T> = try {
        DirectoryState.Ready(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        stateOf(error)
    }

    private fun stateOf(error: Throwable): DirectoryState<Nothing> = when (error) {
        is DirectoryUnavailableException -> DirectoryState.Unavailable
        is DirectoryConflictException, is Refusal -> DirectoryState.Failed(error.message.orEmpty())
        else -> DirectoryState.Failed(friendlyFirestoreMessage(error))
    }

    private fun problemOf(state: DirectoryState<*>): String =
        (state as? DirectoryState.Failed)?.message ?: "Каталогът не позволи тази промяна. Отворете записа отново и опитайте пак."
}

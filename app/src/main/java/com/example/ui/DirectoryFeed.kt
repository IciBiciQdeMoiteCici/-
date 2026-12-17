package com.example.ui

import com.example.data.directory.DirectoryBadge
import com.example.data.directory.DirectoryEntry
import com.example.data.directory.DirectoryFilter
import com.example.data.directory.DirectoryFinder
import com.example.data.directory.DirectoryMatches
import com.example.data.directory.DirectoryProfession
import com.example.data.directory.DirectoryRank
import com.example.data.directory.DirectoryRanking
import com.example.data.directory.DirectorySearch
import com.example.data.directory.ReviewSummary
import com.example.data.remote.ProfileReview
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TYPING_PAUSE_MS = 350L
internal const val DIRECTORY_KEEP_LISTENING_MS = 5_000L

/** How a list of businesses is ordered below its first three. */
enum class DirectorySort(val label: String) {
    NAME("По име"),
    RATING("По оценка"),
    NEWEST("Най-нови"),
    DETAILS("Най-пълни данни")
}

/** A business in a list: its reviews come only from УслугиБГ, and so do its marks and its place. */
data class BusinessItem(
    val entry: DirectoryEntry,
    val reviews: ReviewSummary = ReviewSummary(),
    val badges: List<DirectoryBadge> = emptyList(),
    val rank: DirectoryRank? = null
)

data class DirectoryListing(
    /** The top three of one service or category in one settlement. Empty when nobody meets the criteria. */
    val featured: List<BusinessItem> = emptyList(),
    val items: List<BusinessItem> = emptyList(),
    val elsewhere: List<BusinessItem> = emptyList(),
    val city: String = "",
    val professions: List<DirectoryProfession> = emptyList(),
    val hasMore: Boolean = false,
    val sort: DirectorySort = DirectorySort.NAME,
    /** True when the search is about one group that has a top three, even if nobody is in it yet. */
    val hasRanking: Boolean = false,
    val fromCache: Boolean = false
) {
    val count: Int get() = featured.size + items.size
}

/** Puts the reviews, the marks and the place beside a stored record, for one moment in time. */
internal class BusinessItems(private val reviews: List<ProfileReview>, val today: Long) {
    private val known = HashMap<String, ReviewSummary>()

    fun reviewsOf(owner: String): ReviewSummary = known.getOrPut(owner) { DirectoryRanking.summarize(reviews, owner, today) }

    fun item(entry: DirectoryEntry, rank: DirectoryRank? = null, isTopApproved: Boolean = false): BusinessItem {
        val own = reviewsOf(entry.ownerUserId)
        return BusinessItem(entry, own, DirectoryRanking.badgesOf(entry, own, today, isTopApproved = isTopApproved), rank)
    }
}

/** One list of businesses: what is wanted, the pages read so far, and the same with today's reviews. */
internal class DirectoryFeed(
    private val scope: CoroutineScope,
    private val finder: DirectoryFinder,
    reviews: StateFlow<List<ProfileReview>>,
    private val today: () -> Long,
    private val load: suspend (suspend () -> DirectoryMatches) -> DirectoryState<DirectoryMatches>,
    private val onProblem: (DirectoryState<*>) -> Unit
) {
    private data class Wanted(val filter: DirectoryFilter, val sort: DirectorySort)
    private class Found(val sort: DirectorySort, val matches: DirectoryMatches)

    private val wanted = MutableStateFlow<Wanted?>(null)
    private val attempt = MutableStateFlow(0)
    private val found = MutableStateFlow<DirectoryState<Found>>(DirectoryState.Loading)

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore.asStateFlow()

    val listing: StateFlow<DirectoryState<DirectoryListing>> =
        combine(found, reviews) { state, all -> state.map { listingOf(it, BusinessItems(all, today())) } }
            .stateIn(scope, SharingStarted.WhileSubscribed(DIRECTORY_KEEP_LISTENING_MS), DirectoryState.Loading)

    init {
        scope.launch {
            var lastText = ""
            combine(wanted.filterNotNull(), attempt) { wanted, _ -> wanted }.collectLatest { (filter, sort) ->
                val typing = filter.text.isNotBlank() && filter.text != lastText
                lastText = filter.text
                if (typing) delay(TYPING_PAUSE_MS)
                found.value = DirectoryState.Loading
                found.value = load {
                    // The database keeps the businesses by name only; any other order needs all of them.
                    if (sort == DirectorySort.NAME) finder.find(filter) else finder.findAll(filter)
                }.map { Found(sort, it) }
            }
        }
    }

    /** Searches only when asked to, so people who never open the directory cost no reads. */
    fun search(filter: DirectoryFilter, sort: DirectorySort) {
        wanted.value = Wanted(filter.copy(text = filter.text.trim()), sort)
    }

    fun retry() {
        finder.forget()
        attempt.value++
    }

    fun loadMore() {
        val asked = wanted.value ?: return
        val shown = (found.value as? DirectoryState.Ready)?.data ?: return
        if (shown.matches.next == null || _loadingMore.value) return
        _loadingMore.value = true
        scope.launch {
            val more = load { finder.findMore(asked.filter, shown.matches) }
            // The person may have changed the search meanwhile; then this page belongs to nobody.
            if (wanted.value == asked) {
                if (more is DirectoryState.Ready) found.value = more.map { Found(asked.sort, it) } else onProblem(more)
            }
            _loadingMore.value = false
        }
    }

    private fun listingOf(found: Found, build: BusinessItems): DirectoryListing {
        val matches = found.matches
        val plan = matches.plan
        val group = plan.professions.singleOrNull()?.label ?: plan.category?.shortName.orEmpty()
        val top = DirectoryRanking.topThree(matches.candidates, build::reviewsOf, build.today)
        val ranks = DirectoryRanking.ranks(matches.candidates, group, build::reviewsOf, build.today)
        val allPool = (matches.entries + matches.candidates + matches.elsewhere).distinctBy { it.id }
        val topApproved = DirectoryRanking.topApprovedIds(allPool, build::reviewsOf, build.today)
        return DirectoryListing(
            featured = top.map { build.item(it, ranks[it.id], isTopApproved = it.id in topApproved) },
            items = matches.entries.filter { it.id !in ranks }.map { build.item(it, isTopApproved = it.id in topApproved) }.ordered(found.sort),
            elsewhere = matches.elsewhere.map { build.item(it, isTopApproved = it.id in topApproved) },
            city = plan.city,
            professions = plan.professions,
            hasMore = matches.next != null,
            sort = found.sort,
            hasRanking = plan.featuredKeys.isNotEmpty(),
            fromCache = matches.fromCache
        )
    }

    /** Equal businesses always follow by name, so the order never changes by chance. */
    private fun List<BusinessItem>.ordered(sort: DirectorySort): List<BusinessItem> {
        val byName = compareBy<BusinessItem>({ DirectorySearch.sortName(it.entry.name) }, { it.entry.id })
        return when (sort) {
            DirectorySort.NAME -> this
            DirectorySort.RATING -> sortedWith(
                compareByDescending<BusinessItem> { it.entry.rating }
                    .thenByDescending { if (it.reviews.count == 0) 0.0 else DirectoryRanking.score(it.entry, it.reviews) }
                    .then(byName)
            )
            DirectorySort.NEWEST -> sortedWith(compareByDescending<BusinessItem> { addedOn(it.entry) }.then(byName))
            DirectorySort.DETAILS -> sortedWith(compareByDescending<BusinessItem> { DirectoryRanking.completeness(it.entry) }.then(byName))
        }
    }
}

/** The day the business appeared in the directory, or the day its data was collected. */
internal fun addedOn(entry: DirectoryEntry): Long = entry.addedOnDay ?: entry.importedOnDay

internal inline fun <T, R> DirectoryState<T>.map(change: (T) -> R): DirectoryState<R> = when (this) {
    is DirectoryState.Ready -> DirectoryState.Ready(change(data))
    is DirectoryState.Failed -> this
    DirectoryState.Loading -> DirectoryState.Loading
    DirectoryState.Unavailable -> DirectoryState.Unavailable
}

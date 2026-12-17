package com.example.data.directory

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** The answer to one search. */
data class DirectoryMatches(
    val plan: SearchPlan,
    /** What was asked for: names like the text first, then the service in the chosen place. */
    val entries: List<DirectoryEntry>,
    /** Verified businesses of the same service and settlement, from which the top three are chosen. */
    val candidates: List<DirectoryEntry> = emptyList(),
    /** Matches in other places, when the chosen one has few. */
    val elsewhere: List<DirectoryEntry> = emptyList(),
    val next: PageCursor? = null,
    /** Some of it was saved on the phone earlier, because there is no connection now. */
    val fromCache: Boolean = false
)

/**
 * Runs searches and remembers the last answers for a few minutes. Every read counts against the
 * project's daily limit, which the directory shares with the rest of the app.
 */
class DirectoryFinder(
    private val repository: DirectoryRepository,
    private val now: () -> Long = System::currentTimeMillis
) {
    private class Remembered(val at: Long, val matches: DirectoryMatches)

    private val recent = LinkedHashMap<DirectoryFilter, Remembered>()

    fun forget() = recent.clear()

    suspend fun find(filter: DirectoryFilter): DirectoryMatches {
        recent[filter]?.takeIf { now() - it.at < KEEP_MS }?.let { return it.matches }
        return (if (filter.remoteOnly) findRemote(filter) else search(filter)).also { remember(filter, it) }
    }

    suspend fun findMore(filter: DirectoryFilter, shown: DirectoryMatches, limit: Int = PAGE_SIZE): DirectoryMatches {
        val page = repository.find(shown.plan.mainKeys, limit, shown.next ?: return shown)
        return shown.copy(
            entries = (shown.entries + page.entries).distinctBy { it.id },
            next = page.next,
            fromCache = shown.fromCache || page.fromCache
        ).also { remember(filter, it) }
    }

    /**
     * What a search finds, page after page up to [ALL_LIMIT]. Needed to put businesses in another
     * order than by name, and to describe a whole settlement. [DirectoryMatches.next] tells whether
     * something was left out.
     */
    suspend fun findAll(filter: DirectoryFilter): DirectoryMatches {
        var found = find(filter)
        while (found.next != null && found.entries.size < ALL_LIMIT) {
            found = findMore(filter, found, minOf(GROUP_LIMIT, ALL_LIMIT - found.entries.size))
        }
        return found
    }

    /** All verified businesses in [city], for the home screen's top three. */
    suspend fun verifiedIn(city: String): List<DirectoryEntry> =
        repository.find(DirectorySearch.verifiedIn(city), GROUP_LIMIT).entries

    /** The verified businesses [entry] is ranked against. */
    suspend fun rivalsOf(entry: DirectoryEntry): List<DirectoryEntry> =
        DirectorySearch.rivalKeys(entry).takeIf { it.isNotEmpty() }?.let { repository.find(it, GROUP_LIMIT).entries }.orEmpty()

    /** All visible businesses in the same (category, city) group to determine the top-3 APPROVED badges. */
    suspend fun categoryRivalsOf(entry: DirectoryEntry): List<DirectoryEntry> =
        if (entry.category.isBlank() || entry.city.isBlank()) emptyList()
        else repository.find(listOf("k:${entry.category}@c:${entry.city}"), GROUP_LIMIT).entries

    private suspend fun search(filter: DirectoryFilter): DirectoryMatches = coroutineScope {
        val plan = DirectorySearch.plan(filter)
        val byService = async {
            if (plan.mainKeys.isEmpty()) DirectoryPage(emptyList(), null) else repository.find(plan.mainKeys, PAGE_SIZE)
        }
        val byName = async {
            plan.nameKey?.let { repository.find(listOf(it), GROUP_LIMIT).entries }.orEmpty()
                .filter { DirectorySearch.nameMatches(it, plan.nameWords) && offers(it, filter) }
        }
        val candidates = async {
            if (plan.featuredKeys.isEmpty()) emptyList() else repository.find(plan.featuredKeys, GROUP_LIMIT).entries
        }
        val page = byService.await()
        val (namedHere, namedElsewhere) = byName.await().partition { plan.city.isEmpty() || it.city == plan.city }
        val entries = (namedHere + page.entries).distinctBy { it.id }
        val nearby = if (entries.size >= FEW || plan.nearbyKeys.isEmpty()) emptyList() else {
            repository.find(plan.nearbyKeys, PAGE_SIZE).entries.filter { it.city != plan.city }
        }
        DirectoryMatches(
            plan = plan,
            // A stable sort: the chosen district first, otherwise the order stays as it was.
            entries = if (plan.district.isEmpty()) entries else entries.sortedByDescending { it.district == plan.district },
            candidates = candidates.await(),
            elsewhere = (namedElsewhere + nearby).distinctBy { it.id },
            next = page.next,
            fromCache = page.fromCache
        )
    }

    private suspend fun findRemote(filter: DirectoryFilter): DirectoryMatches {
        val plan = DirectorySearch.plan(filter.copy(place = ""))
        val entries = repository.findRemote(GROUP_LIMIT).filter { entry ->
            offers(entry, filter) && (plan.nameWords.isEmpty() || DirectorySearch.nameMatches(entry, plan.nameWords) ||
                plan.professions.any { it.id in entry.professions })
        }
        return DirectoryMatches(plan, entries)
    }

    private fun offers(entry: DirectoryEntry, filter: DirectoryFilter): Boolean =
        (filter.category == null || entry.category == filter.category.name) &&
            (filter.profession == null || filter.profession in entry.professions)

    private fun remember(filter: DirectoryFilter, matches: DirectoryMatches) {
        recent.remove(filter)
        recent[filter] = Remembered(now(), matches)
        while (recent.size > MAX_REMEMBERED) recent.remove(recent.keys.first())
    }

    companion object {
        const val PAGE_SIZE = 20

        /** With fewer matches than this, businesses from nearby places are offered too. */
        const val FEW = 6

        /** The security rules refuse longer lists; one more is read to know whether there is a next page. */
        const val GROUP_LIMIT = 49

        /** Where [findAll] stops: more than any settlement has today, and never the whole directory at will. */
        const val ALL_LIMIT = 150
        private const val KEEP_MS = 5 * 60_000L
        private const val MAX_REMEMBERED = 20
    }
}

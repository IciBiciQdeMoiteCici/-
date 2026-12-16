package com.example.data.directory

import com.example.data.location.BulgarianLocations
import com.example.data.location.PlaceKind
import com.example.data.remote.ServiceCategory

/** What a person is looking for in the directory. */
data class DirectoryFilter(
    val text: String = "",
    val category: ServiceCategory? = null,
    /** A [DirectoryProfession.id], or null for the whole category. */
    val profession: String? = null,
    /** A place label, or "" for the whole country. */
    val place: String = "",
    /** Only businesses that said they work online or in the whole country. */
    val remoteOnly: Boolean = false
)

/** A [DirectoryFilter] turned into search keys. Each list of keys is one database query. */
data class SearchPlan(
    /** Businesses by service and place. Empty when the text can only be a name. */
    val mainKeys: List<String>,
    /** Businesses with a name like the text, or null when no name was typed. */
    val nameKey: String?,
    val nameWords: List<String>,
    /** Verified businesses of one service in one settlement: the group the top three come from. */
    val featuredKeys: List<String>,
    /** The same service in the rest of the province. */
    val nearbyKeys: List<String>,
    val city: String,
    val district: String,
    val professions: List<DirectoryProfession>,
    /** The chosen category, when the search is about the whole of it. */
    val category: ServiceCategory? = null
)

/**
 * Search keys let one index answer every search. A business stores a short list of keys, and each
 * search asks for one of them:
 *
 *     p:mechanic@c:Пловдив     car repair in Plovdiv          k:AUTO_MOVING@o:Пловдив   a category in a province
 *     +p:mechanic@c:Пловдив    the same, verified only        n:minch                   a name that starts like this
 */
object DirectorySearch {

    private const val ANYWHERE = "*"
    private const val MAX_NAME_KEYS = 30
    private val prefixLengths = listOf(3, 4, 5, 6, 8)
    private val notWord = Regex("[^\\p{L}\\p{N}]+")
    private val stopWords = setOf(
        "eood", "ood", "ead", "ad", "et", "ltd", "llc", "gr", "za", "na", "ot", "do", "po", "pri", "and", "the", "of",
        "firma", "firmi", "usluga", "uslugi"
    )

    /** Lower-case Latin words, so "Видос" and "vidos" are the same word. */
    fun fold(text: String): List<String> =
        text.lowercase().split(notWord).filter { it.isNotEmpty() }
            .map { word -> word.map { BulgarianLocations.transliterate(it.toString()) }.joinToString("") }

    /** The words of [text] that say something: no legal forms, prepositions or "услуги". */
    fun words(text: String): List<String> = fold(text).filter { it.length >= 2 && it !in stopWords }

    /** Lists are ordered by this: the name without quotes and legal form. */
    fun sortName(name: String): String = DuplicateDetector.normalizeName(name).ifBlank { name.trim().lowercase() }.take(120)

    private fun nameKey(word: String): String =
        "n:" + word.take(prefixLengths.lastOrNull { it <= word.length } ?: word.length)

    private fun nameKeys(name: String): List<String> =
        words(name).flatMap { word ->
            if (word.length < prefixLengths.first()) listOf("n:$word")
            else prefixLengths.filter { it <= word.length }.map { "n:" + word.take(it) }
        }.distinct().take(MAX_NAME_KEYS)

    /** The keys stored with a business. A business that may not be shown has none. */
    fun keysOf(entry: DirectoryEntry): List<String> {
        if (!entry.isVisible) return emptyList()
        val services = entry.professions.map { "p:$it" } + "k:${entry.category}"
        val places = listOfNotNull(
            "c:${entry.city}", entry.province.takeIf { it.isNotBlank() }?.let { "o:$it" }, ANYWHERE
        )
        val plain = (services + ANYWHERE).flatMap { service -> places.map { "$service@$it" } }
        val verified = if (entry.isOwnerVerified) (services + ANYWHERE).map { "+$it@c:${entry.city}" } else emptyList()
        return plain + verified + nameKeys(entry.name)
    }

    /** The keys of every verified business that competes with [entry] for a place in the top three. */
    fun rivalKeys(entry: DirectoryEntry): List<String> = entry.professions.map { "+p:$it@c:${entry.city}" }

    /** Every verified business in [city], whatever it does. */
    fun verifiedIn(city: String): List<String> = listOf("+$ANYWHERE@c:$city")

    /** True when every typed word starts some word of the name. */
    fun nameMatches(entry: DirectoryEntry, words: List<String>): Boolean {
        val own = fold(entry.name)
        return words.all { word -> own.any { it.startsWith(word) } }
    }

    fun plan(filter: DirectoryFilter): SearchPlan {
        val rawWords = filter.text.trim().split(notWord).filter { it.isNotEmpty() }
        val (typedCity, otherWords) = if (filter.place.isBlank()) takeCity(rawWords) else "" to rawWords
        val place = BulgarianLocations.resolve(filter.place.ifBlank { typedCity })
        val city = when (place.kind) {
            PlaceKind.AREA -> ""
            PlaceKind.CUSTOM -> place.label
            else -> place.city
        }
        val district = if (place.kind == PlaceKind.DISTRICT || place.kind == PlaceKind.NEIGHBORHOOD) place.label else ""

        val words = words(otherWords.joinToString(" "))
        val typed = words.map { word ->
            DirectoryProfessions.matching(word).filter { filter.category == null || it.category == filter.category }
        }
        val fromText = typed.reduceOrNull { a, b -> a.filter { it in b } }.orEmpty()
        val chosen = filter.profession?.let(DirectoryProfessions::byId)
        val professions = when {
            chosen != null && (words.isEmpty() || chosen in fromText) -> listOf(chosen)
            chosen != null -> emptyList()
            else -> fromText
        }
        val services = when {
            professions.isNotEmpty() -> professions.map { "p:${it.id}" }
            words.isNotEmpty() -> emptyList()
            filter.category != null -> listOf("k:${filter.category.name}")
            else -> listOf(ANYWHERE)
        }
        val at = if (city.isEmpty()) ANYWHERE else "c:$city"
        val oneGroup = services.size == 1 && services.first() != ANYWHERE && city.isNotEmpty()
        return SearchPlan(
            mainKeys = services.map { "$it@$at" }.take(MAX_KEYS_PER_QUERY),
            nameKey = words.maxByOrNull { it.length }?.let(::nameKey),
            nameWords = words,
            featuredKeys = if (oneGroup) services.map { "+$it@$at" } else emptyList(),
            nearbyKeys = if (city.isEmpty()) emptyList() else {
                provincesAround(city).flatMap { province -> services.map { "$it@o:$province" } }.take(MAX_KEYS_PER_QUERY)
            },
            city = city,
            district = district,
            professions = professions,
            category = filter.category?.takeIf { professions.isEmpty() && words.isEmpty() }
        )
    }

    /** Firestore accepts at most 30 values in one "contains any" condition. */
    private const val MAX_KEYS_PER_QUERY = 30

    /** Sofia belongs to its own province and is the centre of the one around it. */
    private fun provincesAround(city: String): List<String> {
        val own = BulgarianLocations.resolve(city).province
        return BulgarianLocations.provinces.filter { it.name == own || it.center == city }.map { it.name }
    }

    /** "климатик стара загора" names a town: take it out of the words and use it as the place. */
    private fun takeCity(words: List<String>): Pair<String, List<String>> {
        for (size in 2 downTo 1) {
            for (start in 0..words.size - size) {
                val place = BulgarianLocations.resolve(words.subList(start, start + size).joinToString(" "))
                if (place.kind == PlaceKind.CITY || place.kind == PlaceKind.TOWN) {
                    return place.label to words.filterIndexed { i, _ -> i !in start until start + size }
                }
            }
        }
        return "" to words
    }
}
